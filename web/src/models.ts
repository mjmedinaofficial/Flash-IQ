/**
 * Data model shared with the Android app. Field names match the Firestore documents
 * written by the Kotlin code, so both apps read and write the same data.
 */

export const Roles = { ADMIN: "ADMIN", STUDENT: "STUDENT" } as const;

export interface User {
  id: string;
  username: string;
  role: string;
  displayName: string;
  email: string;
  createdAt: number;
}

export interface Subject {
  id: string;
  title: string;
  description: string;
  color: string;
  createdAt: number;
  icon: string;
  dueDate: number;
}

export interface Flashcard {
  id: string;
  subjectId: string;
  question: string;
  answer: string;
  assignedUserIds: string[];
  hint: string;
  createdAt: number;
  imageData: string;
  order: number;
}

export interface StudentGroup {
  id: string;
  name: string;
  memberIds: string[];
  createdAt: number;
}

/** Same scheme as the Android app: current time in milliseconds. */
export const newId = () => Date.now().toString();

export const isAdmin = (u: User | null | undefined) => u?.role === Roles.ADMIN;

/** Admins see every card; students see only cards assigned to them. */
export function cardsFor(user: User | null, cards: Flashcard[]): Flashcard[] {
  if (!user) return [];
  const list = isAdmin(user) ? cards : cards.filter((c) => c.assignedUserIds.includes(user.id));
  return [...list].sort((a, b) => a.order - b.order);
}

/** Students who are on every card of a deck ("assigned the deck"). */
export function deckStudentIds(deckCards: Flashcard[]): Set<string> {
  if (deckCards.length === 0) return new Set();
  let ids = new Set(deckCards[0].assignedUserIds);
  for (const card of deckCards.slice(1)) {
    ids = new Set([...ids].filter((id) => card.assignedUserIds.includes(id)));
  }
  return ids;
}

export function friendlyError(error: unknown): string {
  const code = (error as { code?: string })?.code ?? "";
  const map: Record<string, string> = {
    "auth/invalid-email": "Enter a valid email address.",
    "auth/wrong-password": "Incorrect email or password.",
    "auth/invalid-credential": "Incorrect email or password.",
    "auth/invalid-login-credentials": "Incorrect email or password.",
    "auth/user-not-found": "No account found for that email.",
    "auth/email-already-in-use": "That email is already registered.",
    "auth/weak-password": "Password must be at least 6 characters.",
    "auth/too-many-requests": "Too many attempts. Try again later.",
    "auth/user-disabled": "This account has been disabled.",
    "auth/operation-not-allowed": "Email/password sign-in is not enabled in Firebase.",
    "auth/network-request-failed": "Cannot reach Firebase. Check your internet connection.",
    "auth/api-key-not-valid.-please-pass-a-valid-api-key.": "The Firebase API key in .env.local is not valid.",
    "permission-denied": "Firestore denied this request. Check the security rules.",
    unavailable: "Cannot reach Firebase. Check your internet connection.",
  };
  if (map[code]) return map[code];
  return (error as Error)?.message || "Something went wrong.";
}

// ---------------------------------------------------------------------------
// Dates
// ---------------------------------------------------------------------------

/** Days since 1970 in local time — identical to the Android app's `today()`. */
export function today(now = Date.now()): number {
  const offset = new Date(now).getTimezoneOffset() * 60_000;
  return Math.floor((now - offset) / 86_400_000);
}

/** "Due in 3 days" etc. Second value is true when urgent. */
export function dueLabel(dueDate: number): [string, boolean] | null {
  if (!dueDate || dueDate <= 0) return null;
  const diff = today(dueDate) - today();
  if (diff < 0) return ["Overdue", true];
  if (diff === 0) return ["Due today", true];
  if (diff === 1) return ["Due tomorrow", true];
  if (diff < 7) return [`Due in ${diff} days`, false];
  return ["Due " + new Date(dueDate).toLocaleDateString(undefined, { month: "short", day: "numeric" }), false];
}

export const plural = (n: number, word: string) => `${n} ${word}${n === 1 ? "" : "s"}`;
