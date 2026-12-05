import { doc, onSnapshot, setDoc } from "firebase/firestore";
import { useEffect, useSyncExternalStore } from "react";
import { db } from "../firebase";
import { today } from "../models";

/** Leitner box and next review day for one card. */
export interface SrsEntry {
  box: number;
  dueDay: number;
}

export interface UserProgress {
  known: string[];
  starred: string[];
  pinnedDecks: string[];
  days: number[];
  lastDeck: string;
  srs: Record<string, SrsEntry>;
  dailyGoal: number;
  todayDay: number;
  todayCount: number;
  updatedAt: number;
}

const empty = (): UserProgress => ({
  known: [], starred: [], pinnedDecks: [], days: [], lastDeck: "", srs: {},
  dailyGoal: 20, todayDay: 0, todayCount: 0, updatedAt: 0,
});

/** Review gaps in days for Leitner boxes 1–5 (same as Android). */
const BOX_INTERVALS = [0, 1, 3, 7, 14, 30];

// The JSON layout matches Android's org.json output so both apps can read each other's progress.
function toJson(p: UserProgress): string {
  const srs: Record<string, [number, number]> = {};
  for (const [id, e] of Object.entries(p.srs)) srs[id] = [e.box, e.dueDay];
  return JSON.stringify({
    known: p.known, starred: p.starred, pinned: p.pinnedDecks, days: p.days,
    lastDeck: p.lastDeck, srs, goal: p.dailyGoal, todayDay: p.todayDay,
    todayCount: p.todayCount, updatedAt: p.updatedAt,
  });
}

function fromJson(raw: string | null | undefined): UserProgress {
  if (!raw) return empty();
  try {
    const o = JSON.parse(raw);
    const srs: Record<string, SrsEntry> = {};
    for (const [id, v] of Object.entries(o.srs ?? {})) {
      const [box, dueDay] = v as [number, number];
      srs[id] = { box, dueDay };
    }
    return {
      known: o.known ?? [], starred: o.starred ?? [], pinnedDecks: o.pinned ?? [], days: o.days ?? [],
      lastDeck: o.lastDeck ?? "", srs, dailyGoal: o.goal ?? 20, todayDay: o.todayDay ?? 0,
      todayCount: o.todayCount ?? 0, updatedAt: o.updatedAt ?? 0,
    };
  } catch {
    return empty();
  }
}

export const isDue = (p: UserProgress, cardId: string) => (p.srs[cardId]?.dueDay ?? -Infinity) <= today();
export const answeredToday = (p: UserProgress) => (p.todayDay === today() ? p.todayCount : 0);

export function streak(p: UserProgress): number {
  const days = new Set(p.days);
  let day = today();
  if (!days.has(day)) day -= 1;
  let count = 0;
  while (days.has(day)) {
    count++;
    day--;
  }
  return count;
}

/**
 * Local-first progress store: reads are instant from localStorage, every change is
 * mirrored to Firestore `progress/{uid}`, and newer cloud copies (e.g. from the phone) win.
 */
class ProgressStore {
  private cache = new Map<string, UserProgress>();
  private listeners = new Set<() => void>();

  get(uid: string): UserProgress {
    if (!this.cache.has(uid)) this.cache.set(uid, fromJson(localStorage.getItem(`progress_${uid}`)));
    return this.cache.get(uid)!;
  }

  subscribe = (fn: () => void) => {
    this.listeners.add(fn);
    return () => this.listeners.delete(fn);
  };

  private set(uid: string, value: UserProgress, push: boolean) {
    this.cache.set(uid, value);
    localStorage.setItem(`progress_${uid}`, toJson(value));
    this.listeners.forEach((l) => l());
    if (push && db) {
      setDoc(doc(db, "progress", uid), { json: toJson(value), updatedAt: value.updatedAt }).catch(() => {});
    }
  }

  /** Live-syncs with the cloud copy while the user is signed in. */
  watch(uid: string): () => void {
    if (!db || !uid) return () => {};
    return onSnapshot(doc(db, "progress", uid), (snap) => {
      const remote = fromJson(snap.get("json"));
      const local = this.get(uid);
      if (remote.updatedAt > local.updatedAt) this.set(uid, remote, false);
      else if (local.updatedAt > remote.updatedAt && local.updatedAt > 0) this.set(uid, local, true);
    });
  }

  update(uid: string, change: (p: UserProgress) => UserProgress) {
    if (!uid) return;
    this.set(uid, { ...change(this.get(uid)), updatedAt: Date.now() }, true);
  }

  answer(uid: string, cardId: string, deckId: string, known: boolean) {
    this.update(uid, (p) => {
      const day = today();
      const box = known ? Math.min((p.srs[cardId]?.box ?? 0) + 1, 5) : 0;
      const due = day + (known ? BOX_INTERVALS[box] : 0);
      return {
        ...p,
        known: known ? [...new Set([...p.known, cardId])] : p.known.filter((id) => id !== cardId),
        srs: { ...p.srs, [cardId]: { box, dueDay: due } },
        days: [...new Set([...p.days, day])],
        lastDeck: deckId,
        todayDay: day,
        todayCount: (p.todayDay === day ? p.todayCount : 0) + 1,
      };
    });
  }

  resetDeck(uid: string, cardIds: string[]) {
    const ids = new Set(cardIds);
    this.update(uid, (p) => {
      const srs = { ...p.srs };
      ids.forEach((id) => delete srs[id]);
      return { ...p, known: p.known.filter((id) => !ids.has(id)), srs };
    });
  }

  toggleStar(uid: string, cardId: string) {
    this.update(uid, (p) => ({
      ...p,
      starred: p.starred.includes(cardId) ? p.starred.filter((id) => id !== cardId) : [...p.starred, cardId],
    }));
  }

  togglePin(uid: string, deckId: string) {
    this.update(uid, (p) => ({
      ...p,
      pinnedDecks: p.pinnedDecks.includes(deckId) ? p.pinnedDecks.filter((id) => id !== deckId) : [...p.pinnedDecks, deckId],
    }));
  }

  setGoal(uid: string, goal: number) {
    this.update(uid, (p) => ({ ...p, dailyGoal: goal }));
  }
}

export const progressStore = new ProgressStore();

/** Current progress for a user, re-rendering on every change. */
export function useProgress(uid: string | undefined): UserProgress {
  useEffect(() => (uid ? progressStore.watch(uid) : undefined), [uid]);
  return useSyncExternalStore(progressStore.subscribe, () => (uid ? progressStore.get(uid) : EMPTY));
}

const EMPTY = empty();
