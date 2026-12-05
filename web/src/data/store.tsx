import { deleteApp, initializeApp } from "firebase/app";
import {
  createUserWithEmailAndPassword,
  getAuth,
  onAuthStateChanged,
  sendPasswordResetEmail,
  signInWithEmailAndPassword,
  signOut as fbSignOut,
} from "firebase/auth";
import {
  arrayRemove,
  collection,
  deleteDoc,
  doc,
  getDoc,
  getDocs,
  limit,
  onSnapshot,
  orderBy,
  query,
  setDoc,
  updateDoc,
  where,
  writeBatch,
  type DocumentData,
  type DocumentSnapshot,
} from "firebase/firestore";
import { createContext, useContext, useEffect, useMemo, useState, type ReactNode } from "react";
import { auth, db, firebaseConfig } from "../firebase";
import { newId, Roles, type Flashcard, type StudentGroup, type Subject, type User } from "../models";

// ---------------------------------------------------------------------------
// Document mapping (same fields as the Android factories)
// ---------------------------------------------------------------------------

const userFrom = (d: DocumentSnapshot<DocumentData>): User | null => {
  const v = d.data();
  if (!v || typeof v.username !== "string") return null;
  return {
    id: d.id,
    username: v.username,
    role: v.role ?? Roles.STUDENT,
    displayName: v.displayName ?? "",
    email: v.email ?? "",
    createdAt: v.createdAt ?? 0,
  };
};

const subjectFrom = (d: DocumentSnapshot<DocumentData>): Subject | null => {
  const v = d.data();
  if (!v || typeof v.title !== "string") return null;
  return {
    id: d.id,
    title: v.title,
    description: v.description ?? "",
    color: v.color ?? "#007AFF",
    createdAt: v.createdAt ?? 0,
    icon: v.icon ?? "cards",
    dueDate: v.dueDate ?? 0,
  };
};

const cardFrom = (d: DocumentSnapshot<DocumentData>): Flashcard | null => {
  const v = d.data();
  if (!v || typeof v.subjectId !== "string") return null;
  const createdAt = v.createdAt ?? 0;
  return {
    id: d.id,
    subjectId: v.subjectId,
    question: v.question ?? "",
    answer: v.answer ?? "",
    assignedUserIds: Array.isArray(v.assignedUserIds) ? v.assignedUserIds.filter((x: unknown) => typeof x === "string") : [],
    hint: v.hint ?? "",
    createdAt,
    imageData: v.imageData ?? "",
    order: v.order ?? createdAt,
  };
};

const groupFrom = (d: DocumentSnapshot<DocumentData>): StudentGroup | null => {
  const v = d.data();
  if (!v || typeof v.name !== "string") return null;
  return { id: d.id, name: v.name, memberIds: v.memberIds ?? [], createdAt: v.createdAt ?? 0 };
};

const userDoc = (u: User) => ({
  username: u.username, role: u.role, displayName: u.displayName, email: u.email, createdAt: u.createdAt,
});
const subjectDoc = (s: Subject) => ({
  title: s.title, description: s.description, color: s.color, createdAt: s.createdAt, icon: s.icon, dueDate: s.dueDate,
});
const cardDoc = (c: Flashcard) => ({
  subjectId: c.subjectId, question: c.question, answer: c.answer, assignedUserIds: c.assignedUserIds,
  hint: c.hint, createdAt: c.createdAt, imageData: c.imageData, order: c.order,
});

// ---------------------------------------------------------------------------
// Actions
// ---------------------------------------------------------------------------

async function findProfile(uid: string) {
  return userFrom(await getDoc(doc(db, "users", uid)));
}

async function usernameTaken(username: string) {
  const snap = await getDocs(query(collection(db, "users"), where("username", "==", username), limit(1)));
  return !snap.empty;
}

export const api = {
  async signIn(email: string, password: string): Promise<User> {
    const cred = await signInWithEmailAndPassword(auth, email.trim(), password);
    const profile = await findProfile(cred.user.uid);
    if (profile) return profile;
    // The very first account becomes the administrator (same bootstrap rule as Android).
    const any = await getDocs(query(collection(db, "users"), limit(1)));
    if (any.empty) {
      const name = cred.user.email?.split("@")[0] ?? "Admin";
      const admin: User = { id: cred.user.uid, username: name, role: Roles.ADMIN, displayName: name, email: cred.user.email ?? email.trim(), createdAt: Date.now() };
      await setDoc(doc(db, "users", admin.id), userDoc(admin));
      return admin;
    }
    throw new Error("This account has no profile. Ask an administrator to create one.");
  },

  async signUp(username: string, email: string, password: string): Promise<User> {
    const cred = await createUserWithEmailAndPassword(auth, email.trim(), password);
    try {
      if (await usernameTaken(username)) throw new Error("That username is already taken.");
      const student: User = { id: cred.user.uid, username, role: Roles.STUDENT, displayName: username, email: email.trim(), createdAt: Date.now() };
      await setDoc(doc(db, "users", student.id), userDoc(student));
      return student;
    } catch (e) {
      await cred.user.delete().catch(() => {});
      throw e;
    }
  },

  signOut: () => fbSignOut(auth),
  resetPassword: (email: string) => sendPasswordResetEmail(auth, email.trim()),

  /** Creates the account on a temporary second Firebase app so the admin stays signed in. */
  async addStudent(username: string, email: string, password: string) {
    if (await usernameTaken(username)) throw new Error("That username is already taken.");
    const secondary = initializeApp(firebaseConfig, `flashiq-account-creator-${Date.now()}`);
    try {
      const cred = await createUserWithEmailAndPassword(getAuth(secondary), email.trim(), password);
      const student: User = { id: cred.user.uid, username, role: Roles.STUDENT, displayName: username, email: email.trim(), createdAt: Date.now() };
      await setDoc(doc(db, "users", student.id), userDoc(student));
    } finally {
      await deleteApp(secondary).catch(() => {});
    }
  },

  renameUser: (id: string, username: string) =>
    updateDoc(doc(db, "users", id), { username, displayName: username }),

  async removeUser(id: string) {
    await deleteDoc(doc(db, "users", id));
    const assigned = await getDocs(query(collection(db, "flashcards"), where("assignedUserIds", "array-contains", id)));
    if (assigned.empty) return;
    const batch = writeBatch(db);
    assigned.docs.forEach((d) => batch.update(d.ref, { assignedUserIds: arrayRemove(id) }));
    await batch.commit();
  },

  async addSubject(fields: Omit<Subject, "id" | "createdAt">): Promise<string> {
    const s: Subject = { ...fields, id: newId(), createdAt: Date.now() };
    await setDoc(doc(db, "subjects", s.id), subjectDoc(s));
    return s.id;
  },

  saveSubject: (s: Subject) => setDoc(doc(db, "subjects", s.id), subjectDoc(s)),

  async removeSubject(id: string) {
    const cards = await getDocs(query(collection(db, "flashcards"), where("subjectId", "==", id)));
    for (let i = 0; i < cards.docs.length; i += 450) {
      const batch = writeBatch(db);
      cards.docs.slice(i, i + 450).forEach((d) => batch.delete(d.ref));
      await batch.commit();
    }
    await deleteDoc(doc(db, "subjects", id));
  },

  saveCard: (c: Flashcard) => setDoc(doc(db, "flashcards", c.id), cardDoc(c)),

  async saveCards(cards: Flashcard[]) {
    for (let i = 0; i < cards.length; i += 450) {
      const batch = writeBatch(db);
      cards.slice(i, i + 450).forEach((c) => batch.set(doc(db, "flashcards", c.id), cardDoc(c)));
      await batch.commit();
    }
  },

  removeCard: (id: string) => deleteDoc(doc(db, "flashcards", id)),

  saveGroup: (g: StudentGroup) =>
    setDoc(doc(db, "groups", g.id), { name: g.name, memberIds: g.memberIds, createdAt: g.createdAt }),
  removeGroup: (id: string) => deleteDoc(doc(db, "groups", id)),
};

// ---------------------------------------------------------------------------
// Live data context
// ---------------------------------------------------------------------------

interface Store {
  /** undefined while Firebase restores the session. */
  user: User | null | undefined;
  setUser: (u: User | null) => void;
  users: User[];
  subjects: Subject[];
  flashcards: Flashcard[];
  groups: StudentGroup[];
}

const StoreContext = createContext<Store | null>(null);

function useCollection<T>(name: string, map: (d: DocumentSnapshot<DocumentData>) => T | null, enabled: boolean): T[] {
  const [items, setItems] = useState<T[]>([]);
  useEffect(() => {
    if (!enabled) {
      setItems([]);
      return;
    }
    return onSnapshot(
      query(collection(db, name), orderBy("createdAt", "asc")),
      (snap) => setItems(snap.docs.map(map).filter((x): x is T => x !== null)),
      () => {}
    );
  }, [name, enabled]); // eslint-disable-line react-hooks/exhaustive-deps
  return items;
}

export function StoreProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null | undefined>(undefined);

  useEffect(
    () =>
      onAuthStateChanged(auth, async (fbUser) => {
        if (!fbUser) return setUser(null);
        const profile = await findProfile(fbUser.uid).catch(() => null);
        // Keep a profile set by signIn/signUp if the lookup races the write.
        setUser((current) => profile ?? (current?.id === fbUser.uid ? current : null));
      }),
    []
  );

  const signedIn = Boolean(user);
  const users = useCollection("users", userFrom, signedIn);
  const subjects = useCollection("subjects", subjectFrom, signedIn);
  const flashcards = useCollection("flashcards", cardFrom, signedIn);
  const groups = useCollection("groups", groupFrom, signedIn && user?.role === Roles.ADMIN);

  // Pick up renames of the signed-in user.
  const liveUser = useMemo(() => (user ? users.find((u) => u.id === user.id) ?? user : user), [user, users]);

  return (
    <StoreContext.Provider value={{ user: liveUser, setUser, users, subjects, flashcards, groups }}>
      {children}
    </StoreContext.Provider>
  );
}

export function useStore(): Store {
  const s = useContext(StoreContext);
  if (!s) throw new Error("useStore must be used inside StoreProvider");
  return s;
}

/** Students only (no admins). */
export function useStudents(): User[] {
  const { users } = useStore();
  return useMemo(() => users.filter((u) => u.role !== Roles.ADMIN), [users]);
}
