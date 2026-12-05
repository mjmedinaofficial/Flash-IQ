import { Calendar, Check, LayoutGrid, Plus, Rows3, UserX, Users } from "lucide-react";
import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { api, useStore, useStudents } from "../../data/store";
import { dueLabel, friendlyError, plural, type Subject } from "../../models";
import { DECK_PALETTE, useSettings } from "../../theme";
import { Alert, DECK_ICONS, DeckIcon, Empty, Field, Page, Row, SearchBar, Section, Sheet, StatTile, Toggle } from "../../ui/kit";

export default function AdminDecks() {
  const { subjects, flashcards } = useStore();
  const students = useStudents();
  const navigate = useNavigate();
  const [query, setQuery] = useState("");
  const [showNew, setShowNew] = useState(false);
  const [error, setError] = useState("");

  const studentIds = new Set(students.map((s) => s.id));
  const unassigned = flashcards.filter((c) => !c.assignedUserIds.some((id) => studentIds.has(id))).length;
  const visible = subjects.filter((s) => !query || s.title.toLowerCase().includes(query.toLowerCase()));

  return (
    <Page title="Decks" trailing={<button className="btn btn-tinted" style={{ height: 36 }} onClick={() => setShowNew(true)}><Plus size={18} /> New Deck</button>}>
      <div className="stat-grid">
        <StatTile icon={LayoutGrid} color="var(--blue)" value={subjects.length} label="Decks" />
        <StatTile icon={Rows3} color="var(--indigo)" value={flashcards.length} label="Cards" />
        <StatTile icon={Users} color="var(--green)" value={students.length} label="Students" onClick={() => navigate("/admin/students")} />
        <StatTile icon={UserX} color={unassigned ? "var(--orange)" : "var(--gray)"} value={unassigned} label="Unassigned" />
      </div>

      {subjects.length === 0 ? (
        <>
          <Empty icon={LayoutGrid} title="No Decks">A deck is a set of flashcards for one subject. Create one to get started.</Empty>
          <div className="center"><button className="btn btn-primary" onClick={() => setShowNew(true)}>Create Deck</button></div>
        </>
      ) : (
        <>
          {subjects.length > 5 && <SearchBar value={query} onChange={setQuery} placeholder="Search decks" />}
          <Section header="My Decks" large className="inset-66"
            footer={unassigned ? `${plural(unassigned, "card")} ${unassigned === 1 ? "isn’t" : "aren’t"} assigned to any student yet.` : undefined}>
            {visible.map((deck) => {
              const cards = flashcards.filter((c) => c.subjectId === deck.id);
              const assigned = new Set(cards.flatMap((c) => c.assignedUserIds).filter((id) => studentIds.has(id))).size;
              const due = dueLabel(deck.dueDate);
              return (
                <Row key={deck.id} leading={<DeckIcon subject={deck} size={36} />} title={deck.title}
                  subtitle={[plural(cards.length, "card"), plural(assigned, "student"), due?.[0]].filter(Boolean).join(" · ")}
                  chevron onClick={() => navigate(`/admin/deck/${deck.id}`)} />
              );
            })}
          </Section>
        </>
      )}

      {showNew && (
        <DeckSheet title="New Deck" confirmText="Create" onClose={() => setShowNew(false)}
          onSave={async (fields) => {
            try {
              const id = await api.addSubject(fields);
              navigate(`/admin/deck/${id}`);
            } catch (e) {
              setError(friendlyError(e));
            }
          }} />
      )}
      {error && <Alert title="Something Went Wrong" message={error} confirmText="OK" cancelText={null} onClose={() => setError("")} />}
    </Page>
  );
}

/** Create or edit a deck: name, description, color, icon and optional due date. */
export function DeckSheet({
  title, confirmText, initial, onClose, onSave, onDelete,
}: {
  title: string; confirmText: string; initial?: Subject; onClose: () => void;
  onSave: (fields: Omit<Subject, "id" | "createdAt">) => void; onDelete?: () => void;
}) {
  const { dark } = useSettings();
  const [name, setName] = useState(initial?.title ?? "");
  const [description, setDescription] = useState(initial?.description ?? "");
  const [color, setColor] = useState(initial?.color ?? DECK_PALETTE[0][0]);
  const [icon, setIcon] = useState(initial?.icon ?? "cards");
  const [dueDate, setDueDate] = useState(initial?.dueDate ?? 0);
  const shown = (light: string) => (dark ? DECK_PALETTE.find(([l]) => l === light)?.[1] ?? light : light);
  const dateValue = dueDate ? new Date(dueDate - new Date(dueDate).getTimezoneOffset() * 60_000).toISOString().slice(0, 10) : "";

  return (
    <Sheet title={title} confirmText={confirmText} confirmEnabled={name.trim().length > 0} onClose={onClose}
      onConfirm={() => onSave({ title: name.trim(), description: description.trim(), color, icon, dueDate })}>
      <div className="center" style={{ marginBottom: 24 }}><DeckIcon color={shown(color)} icon={icon} size={84} /></div>
      <Section>
        <Field value={name} onChange={setName} placeholder="Deck name" autoFocus />
        <Field value={description} onChange={setDescription} placeholder="Description (optional)" />
      </Section>
      <Section header="Color">
        <div className="row" style={{ justifyContent: "space-between" }}>
          {DECK_PALETTE.map(([light]) => (
            <button key={light} className={"color-dot" + (color === light ? " on" : "")}
              style={{ background: shown(light), ["--dot" as string]: shown(light) }} onClick={() => setColor(light)}>
              {color === light && <Check size={16} strokeWidth={3} />}
            </button>
          ))}
        </div>
      </Section>
      <Section header="Icon">
        <div className="row" style={{ flexWrap: "wrap", gap: 10 }}>
          {DECK_ICONS.map(([key, Icon]) => (
            <button key={key} title={key} className={"icon-choice" + (icon === key ? " on" : "")}
              style={icon === key ? { background: shown(color) } : undefined} onClick={() => setIcon(key)}>
              <Icon size={20} />
            </button>
          ))}
        </div>
      </Section>
      <Section header="Deadline" footer="Students see a countdown on the deck." className="inset-60">
        <Row title="Due Date" badge={Calendar} badgeColor="var(--red)"
          trailing={<Toggle on={dueDate > 0} onChange={(on) => setDueDate(on ? Date.now() + 7 * 86_400_000 : 0)} />} />
        {dueDate > 0 && (
          <div className="field">
            <label>Date</label>
            <input type="date" value={dateValue}
              onChange={(e) => e.target.value && setDueDate(new Date(e.target.value + "T12:00:00").getTime())} />
          </div>
        )}
      </Section>
      {onDelete && (
        <Section><Row title="Delete Deck" danger onClick={onDelete} /></Section>
      )}
    </Sheet>
  );
}
