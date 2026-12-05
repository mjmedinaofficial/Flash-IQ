import { Plus, UserPlus, Users } from "lucide-react";
import { useState } from "react";
import { api, useStore, useStudents } from "../../data/store";
import { friendlyError, newId, plural, type StudentGroup, type User } from "../../models";
import { Alert, Avatar, DeckIcon, Empty, Field, Page, Row, SearchBar, Section, Segmented, Sheet, Toggle, useToast } from "../../ui/kit";

export default function AdminStudents() {
  const { subjects, flashcards, groups } = useStore();
  const students = useStudents();
  const [segment, setSegment] = useState(0);
  const [query, setQuery] = useState("");
  const [showNew, setShowNew] = useState(false);
  const [editingId, setEditingId] = useState<string | null>(null);
  const [editingGroup, setEditingGroup] = useState<StudentGroup | null>(null);
  const [error, setError] = useState("");
  const [toast, showToast] = useToast();
  const onError = (e: unknown) => setError(friendlyError(e));

  const filtered = students
    .filter((s) => !query || (s.username + " " + s.email).toLowerCase().includes(query.toLowerCase()))
    .sort((a, b) => a.username.localeCompare(b.username));
  const sections = new Map<string, User[]>();
  filtered.forEach((s) => {
    const letter = /[a-z]/i.test(s.username[0] ?? "") ? s.username[0].toUpperCase() : "#";
    sections.set(letter, [...(sections.get(letter) ?? []), s]);
  });
  const editing = students.find((s) => s.id === editingId);

  return (
    <Page
      title="Students"
      subtitle={`${plural(students.length, "student")} · ${plural(groups.length, "group")}`}
      trailing={segment === 0
        ? <button className="btn btn-tinted" style={{ height: 36 }} onClick={() => setShowNew(true)}><UserPlus size={18} /> New Student</button>
        : <button className="btn btn-tinted" style={{ height: 36 }} onClick={() => setEditingGroup({ id: newId(), name: "", memberIds: [], createdAt: Date.now() })}><Plus size={18} /> New Group</button>}
    >
      <div style={{ maxWidth: 360, marginBottom: 20 }}>
        <Segmented options={["Students", "Groups"]} selected={segment} onSelect={setSegment} />
      </div>

      {segment === 1 ? (
        groups.length === 0 ? (
          <Empty icon={Users} title="No Groups">Groups are class sections. Assign a deck to a whole group in one click.</Empty>
        ) : (
          <Section className="inset-60" footer="Use groups when assigning a deck to select everyone at once.">
            {groups.map((g) => (
              <Row key={g.id} title={g.name} subtitle={plural(g.memberIds.filter((id) => students.some((s) => s.id === id)).length, "student")}
                badge={Users} badgeColor="var(--teal)" chevron onClick={() => setEditingGroup(g)} />
            ))}
          </Section>
        )
      ) : (
        <>
          <SearchBar value={query} onChange={setQuery} placeholder="Search students" />
          {students.length === 0 ? (
            <Empty icon={Users} title="No Students">Students can sign up from the sign-in screen, or you can add them here.</Empty>
          ) : filtered.length === 0 ? (
            <Empty icon={Users} title="No Results">No students match “{query}”.</Empty>
          ) : (
            [...sections.entries()].sort(([a], [b]) => a.localeCompare(b)).map(([letter, list]) => (
              <Section key={letter} header={letter} className="inset-66">
                {list.map((s) => {
                  const decks = subjects.filter((d) => flashcards.some((c) => c.subjectId === d.id && c.assignedUserIds.includes(s.id))).length;
                  return (
                    <Row key={s.id} leading={<Avatar name={s.username} />} title={s.username} subtitle={s.email}
                      value={plural(decks, "deck")} chevron onClick={() => setEditingId(s.id)} />
                  );
                })}
              </Section>
            ))
          )}
        </>
      )}

      {showNew && <NewStudentSheet onClose={() => setShowNew(false)} onError={onError} onCreated={() => showToast("Student added")} />}
      {editing && <StudentSheet student={editing} onClose={() => setEditingId(null)} onError={onError} />}
      {editingGroup && (
        <GroupSheet group={editingGroup} isNew={!groups.some((g) => g.id === editingGroup.id)} students={students}
          onClose={() => setEditingGroup(null)} onError={onError} />
      )}
      {error && <Alert title="Something Went Wrong" message={error} confirmText="OK" cancelText={null} onClose={() => setError("")} />}
      {toast}
    </Page>
  );
}

function StudentSheet({ student, onClose, onError }: { student: User; onClose: () => void; onError: (e: unknown) => void }) {
  const { subjects, flashcards, groups } = useStore();
  const [username, setUsername] = useState(student.username);
  const [confirmDelete, setConfirmDelete] = useState(false);
  const decks = subjects.filter((d) => flashcards.some((c) => c.subjectId === d.id));
  const memberOf = groups.filter((g) => g.memberIds.includes(student.id));

  const setDeck = (deckId: string, on: boolean) => {
    const changed = flashcards
      .filter((c) => c.subjectId === deckId)
      .filter((c) => c.assignedUserIds.includes(student.id) !== on)
      .map((c) => ({ ...c, assignedUserIds: on ? [...c.assignedUserIds, student.id] : c.assignedUserIds.filter((id) => id !== student.id) }));
    api.saveCards(changed).catch(onError);
  };

  return (
    <Sheet title="Student" confirmText="Done" confirmEnabled={username.trim() !== ""} onClose={onClose}
      onConfirm={() => { if (username.trim() !== student.username) api.renameUser(student.id, username.trim()).catch(onError); }}>
      <div className="center" style={{ marginBottom: 24 }}>
        <Avatar name={username || student.username} size={88} />
        <div className="title2" style={{ marginTop: 10 }}>{username || student.username}</div>
        <div className="subhead secondary">{student.email}</div>
      </div>
      <Section header="Profile">
        <Field label="Username" value={username} onChange={setUsername} />
      </Section>
      {memberOf.length > 0 && (
        <Section header="Groups"><Row title={memberOf.map((g) => g.name).join(", ")} badge={Users} badgeColor="var(--teal)" /></Section>
      )}
      <Section header="Decks" className="inset-60"
        footer={decks.length ? "Turning a deck on gives this student every card in it." : "Create a deck with cards to assign it."}>
        {decks.map((d) => {
          const cards = flashcards.filter((c) => c.subjectId === d.id);
          const on = cards.filter((c) => c.assignedUserIds.includes(student.id)).length;
          return (
            <Row key={d.id} leading={<DeckIcon subject={d} size={30} />} title={d.title} subtitle={`${on} of ${cards.length} cards`}
              trailing={<Toggle on={on === cards.length} onChange={(v) => setDeck(d.id, v)} />} />
          );
        })}
      </Section>
      <Section footer="Removes the account and unassigns it from every card.">
        <Row title="Delete Student" danger onClick={() => setConfirmDelete(true)} />
      </Section>
      {confirmDelete && (
        <Alert title={`Delete “${student.username}”?`} message="They will lose access to all of their flashcards." confirmText="Delete" destructive
          onConfirm={() => { api.removeUser(student.id).catch(onError); onClose(); }} onClose={() => setConfirmDelete(false)} />
      )}
    </Sheet>
  );
}

function NewStudentSheet({ onClose, onError, onCreated }: { onClose: () => void; onError: (e: unknown) => void; onCreated: () => void }) {
  const [username, setUsername] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");
  return (
    <Sheet title="New Student" confirmText="Add" confirmEnabled={Boolean(username && email && password)} onClose={onClose}
      onConfirm={async () => {
        if (!email.includes("@")) { setError("Enter a valid email address."); return false; }
        if (password.length < 6) { setError("Password must be at least 6 characters."); return false; }
        try {
          await api.addStudent(username.trim(), email.trim(), password);
          onCreated();
          return true;
        } catch (e) {
          onError(e);
          return false;
        }
      }}>
      <div className="center" style={{ marginBottom: 24 }}><Avatar name={username || "?"} size={88} /></div>
      <Section footer={error ? <span className="danger">{error}</span> : "The student signs in with this email and password."}>
        <Field label="Username" value={username} onChange={(v) => { setUsername(v); setError(""); }} placeholder="Required" autoFocus />
        <Field label="Email" value={email} onChange={(v) => { setEmail(v); setError(""); }} placeholder="name@school.edu" type="email" />
        <Field label="Password" value={password} onChange={(v) => { setPassword(v); setError(""); }} placeholder="6+ characters" type="password" />
      </Section>
    </Sheet>
  );
}

function GroupSheet({ group, isNew, students, onClose, onError }: { group: StudentGroup; isNew: boolean; students: User[]; onClose: () => void; onError: (e: unknown) => void }) {
  const [name, setName] = useState(group.name);
  const [members, setMembers] = useState<string[]>(group.memberIds);
  const [confirmDelete, setConfirmDelete] = useState(false);
  return (
    <Sheet title={isNew ? "New Group" : "Group"} confirmText={isNew ? "Create" : "Save"} confirmEnabled={name.trim() !== ""} onClose={onClose}
      onConfirm={() => { api.saveGroup({ ...group, name: name.trim(), memberIds: members }).catch(onError); }}>
      <Section footer="For example “BSIT 2A” or “Monday class”.">
        <Field value={name} onChange={setName} placeholder="Group name" autoFocus />
      </Section>
      <Section header={`Members (${members.length})`} className="inset-66">
        {students.length === 0 && <Row title="No students yet" />}
        {[...students].sort((a, b) => a.username.localeCompare(b.username)).map((s) => (
          <Row key={s.id} leading={<Avatar name={s.username} />} title={s.username} subtitle={s.email} checked={members.includes(s.id)}
            onClick={() => setMembers((m) => (m.includes(s.id) ? m.filter((x) => x !== s.id) : [...m, s.id]))} />
        ))}
      </Section>
      {!isNew && <Section><Row title="Delete Group" danger onClick={() => setConfirmDelete(true)} /></Section>}
      {confirmDelete && (
        <Alert title={`Delete “${group.name}”?`} message="Students stay assigned to their decks." confirmText="Delete" destructive
          onConfirm={() => { api.removeGroup(group.id).catch(onError); onClose(); }} onClose={() => setConfirmDelete(false)} />
      )}
    </Sheet>
  );
}
