import {
  ArrowUpDown, CircleCheck, GripHorizontal, Copy, Download, ImagePlus, Image as ImageIcon, ListPlus, Play, Trash2, Upload, Users,
} from "lucide-react";
import { useEffect, useRef, useState } from "react";
import { useNavigate, useParams } from "react-router-dom";
import { api, useStore, useStudents } from "../../data/store";
import { deckStudentIds, dueLabel, friendlyError, newId, plural, type Flashcard } from "../../models";
import { Alert, Avatar, CheckCircle, DeckIcon, Empty, Field, Page, Pill, Row, SearchBar, Section, Sheet, useDeckColor, useToast } from "../../ui/kit";
import { DeckSheet } from "./AdminDecks";

export default function AdminDeck() {
  const { deckId = "" } = useParams();
  const navigate = useNavigate();
  const { subjects, flashcards, groups } = useStore();
  const students = useStudents();
  const [query, setQuery] = useState("");
  const [reordering, setReordering] = useState(false);
  const [editing, setEditing] = useState<Flashcard | "new" | null>(null);
  const [showEdit, setShowEdit] = useState(false);
  const [showAssign, setShowAssign] = useState(false);
  const [showImport, setShowImport] = useState(false);
  const [confirmDeleteDeck, setConfirmDeleteDeck] = useState(false);
  const [pendingDelete, setPendingDelete] = useState<Flashcard | null>(null);
  const [error, setError] = useState("");
  const [toast, showToast] = useToast();
  const onError = (e: unknown) => setError(friendlyError(e));

  const deck = subjects.find((s) => s.id === deckId);
  const color = useDeckColor(deck);
  const studentIds = new Set(students.map((s) => s.id));
  const cards = flashcards.filter((c) => c.subjectId === deckId).sort((a, b) => a.order - b.order);
  const visible = reordering ? cards : cards.filter((c) => !query || (c.question + " " + c.answer).toLowerCase().includes(query.toLowerCase()));
  const fullStudents = [...deckStudentIds(cards)].filter((id) => studentIds.has(id)).length;
  const deadline = deck ? dueLabel(deck.dueDate) : null;

  /** Saves a new card order, reusing the deck's existing order values (same rule as Android). */
  const commitOrder = (next: Flashcard[]) => {
    let slots = cards.map((c) => c.order).sort((a, b) => a - b);
    if (new Set(slots).size < slots.length) slots = slots.map((_, i) => slots[0] + i);
    const changed = next.flatMap((c, i) => (c.order !== slots[i] ? [{ ...c, order: slots[i] }] : []));
    if (changed.length) api.saveCards(changed).catch(onError);
  };

  const exportCsv = () => {
    const quote = (f: string) => (/[",\n]/.test(f) ? `"${f.replace(/"/g, '""')}"` : f);
    const csv = ["term,definition,hint", ...cards.map((c) => [c.question, c.answer, c.hint].map(quote).join(","))].join("\n");
    const url = URL.createObjectURL(new Blob([csv], { type: "text/csv;charset=utf-8" }));
    const a = document.createElement("a");
    a.href = url;
    a.download = `${deck?.title ?? "deck"}.csv`;
    a.click();
    URL.revokeObjectURL(url);
  };

  if (!deck) return <Page title="Deck"><Empty icon={ListPlus} title="Deck Not Found">It may have been deleted.</Empty></Page>;

  return (
    <Page
      title={deck.title}
      subtitle={deck.description || undefined}
      trailing={reordering
        ? <button className="btn-text bold" onClick={() => setReordering(false)}>Done</button>
        : <button className="btn-text" onClick={() => setShowEdit(true)}>Edit</button>}
    >
      <div style={{ display: "flex", alignItems: "center", gap: 8, margin: "-8px 4px 18px", flexWrap: "wrap" }}>
        <DeckIcon subject={deck} size={34} />
        <Pill color={color}>{plural(cards.length, "card")}</Pill>
        <Pill color="var(--green)">{plural(fullStudents, "student")}</Pill>
        {deadline && <Pill color={deadline[1] ? "var(--red)" : "var(--orange)"}>{deadline[0]}</Pill>}
      </div>

      <div className="action-grid">
        <button className="action" onClick={() => setEditing("new")}><ListPlus size={24} />Add Card</button>
        <button className="action" disabled={!cards.length} onClick={() => setShowAssign(true)}><Users size={24} />Assign</button>
        <button className="action" disabled={!cards.length} onClick={() => navigate(`/study/${deckId}/all`)}><Play size={24} />Preview</button>
        <button className="action" onClick={() => setShowImport(true)}><Download size={24} />Import</button>
        <button className="action" disabled={!cards.length} onClick={exportCsv}><Upload size={24} />Export</button>
        <button className="action" disabled={cards.length < 2} onClick={() => setReordering((r) => !r)}><ArrowUpDown size={24} />{reordering ? "Done" : "Reorder"}</button>
      </div>

      {cards.length === 0 ? (
        <>
          <Empty icon={ListPlus} title="No Cards Yet">Add cards one by one, or import a whole list from a spreadsheet.</Empty>
          <div className="center"><button className="btn btn-primary" onClick={() => setEditing("new")}>Add First Card</button></div>
        </>
      ) : (
        <>
          {cards.length > 6 && !reordering && <SearchBar value={query} onChange={setQuery} placeholder="Search cards" />}
          <Section header={reordering ? "Reorder Cards" : `Cards (${visible.length})`}
            footer={reordering ? "Drag a card by its ≡ handle. Students study cards in this order." : "Click a card to edit it."}>
            {reordering ? <ReorderList cards={cards} onCommit={commitOrder} /> : visible.map((card) => {
              const assigned = card.assignedUserIds.filter((id) => studentIds.has(id)).length;
              return (
                <div className="row clickable term-row" key={card.id} onClick={() => setEditing(card)} style={{ cursor: "pointer" }}>
                  <div className="row-main">
                    <div className="headline" style={{ display: "flex", gap: 6, alignItems: "center" }}>
                      {card.imageData && <ImageIcon size={15} className="secondary" />}
                      <span className="clamp1">{card.question}</span>
                    </div>
                    <div className="subhead secondary clamp2">{card.answer}</div>
                  </div>
                  <span className="footnote" style={{ color: assigned ? "var(--label-2)" : "var(--orange)", display: "flex", gap: 4, alignItems: "center" }}>
                    {assigned ? <><Users size={14} /> {assigned}</> : "Unassigned"}
                  </span>
                  <button className="icon-btn" title="Delete card" style={{ color: "var(--red)" }}
                    onClick={(e) => { e.stopPropagation(); setPendingDelete(card); }}>
                    <Trash2 size={17} />
                  </button>
                </div>
              );
            })}
          </Section>
        </>
      )}

      {editing && (
        <CardEditor deckId={deckId} card={editing === "new" ? null : editing} cards={cards} onClose={() => setEditing(null)}
          onSaved={(msg) => showToast(<><CircleCheck size={18} style={{ color: "var(--green)" }} /> {msg}</>)} onError={onError} />
      )}

      {showEdit && (
        <DeckSheet title="Edit Deck" confirmText="Save" initial={deck} onClose={() => setShowEdit(false)}
          onSave={(fields) => api.saveSubject({ ...deck, ...fields }).catch(onError)}
          onDelete={() => setConfirmDeleteDeck(true)} />
      )}

      {showAssign && (
        <AssignSheet cards={cards} onClose={() => setShowAssign(false)} students={students} groups={groups}
          onDone={(selected) => {
            const changed = cards
              .map((c) => ({ ...c, assignedUserIds: [...new Set([...c.assignedUserIds.filter((id) => !studentIds.has(id)), ...selected])] }))
              .filter((c, i) => c.assignedUserIds.slice().sort().join() !== cards[i].assignedUserIds.slice().sort().join());
            api.saveCards(changed).then(() => showToast("Assignments saved")).catch(onError);
          }} />
      )}

      {showImport && (
        <ImportSheet onClose={() => setShowImport(false)} onImport={(rows) => {
          const assignees = [...deckStudentIds(cards)];
          const startOrder = (cards.length ? Math.max(...cards.map((c) => c.order)) : Date.now()) + 1;
          const now = Date.now();
          const newCards: Flashcard[] = rows.map(([question, answer, hint], i) => ({
            id: `${now}_${i}`, subjectId: deckId, question, answer, hint, assignedUserIds: assignees,
            createdAt: now, imageData: "", order: startOrder + i,
          }));
          api.saveCards(newCards).then(() => showToast(`Imported ${plural(newCards.length, "card")}`)).catch(onError);
        }} />
      )}

      {pendingDelete && (
        <Alert title="Delete Card?" message={`“${pendingDelete.question.slice(0, 60)}” will be removed for everyone.`}
          confirmText="Delete" destructive onConfirm={() => api.removeCard(pendingDelete.id).catch(onError)} onClose={() => setPendingDelete(null)} />
      )}
      {confirmDeleteDeck && (
        <Alert title={`Delete “${deck.title}”?`} destructive confirmText="Delete"
          message={cards.length ? `This also deletes its ${plural(cards.length, "card")}. This can’t be undone.` : "This can’t be undone."}
          onConfirm={() => {
            setShowEdit(false);
            api.removeSubject(deck.id).then(() => navigate("/admin")).catch(onError);
          }}
          onClose={() => setConfirmDeleteDeck(false)} />
      )}
      {error && <Alert title="Something Went Wrong" message={error} confirmText="OK" cancelText={null} onClose={() => setError("")} />}
      {toast}
    </Page>
  );
}

// ---------------------------------------------------------------------------
// Drag-to-reorder list
// ---------------------------------------------------------------------------

const ROW_H = 54;

/**
 * Grab a row's handle and drag it. The other rows glide out of the way (CSS transitions),
 * and the new order is saved when you let go. Escape cancels.
 */
function ReorderList({ cards, onCommit }: { cards: Flashcard[]; onCommit: (next: Flashcard[]) => void }) {
  const [drag, setDrag] = useState<{ from: number; startY: number; offset: number } | null>(null);
  // Skip the glide for one frame after a drop so rows don't animate back from their old offsets.
  const [settling, setSettling] = useState(false);

  const over = drag ? Math.max(0, Math.min(cards.length - 1, drag.from + Math.round(drag.offset / ROW_H))) : -1;

  useEffect(() => {
    if (!drag) return;
    const move = (e: PointerEvent) => setDrag((d) => (d ? { ...d, offset: e.clientY - d.startY } : d));
    const finish = (commit: boolean) => {
      setDrag((d) => {
        if (d && commit) {
          const target = Math.max(0, Math.min(cards.length - 1, d.from + Math.round(d.offset / ROW_H)));
          if (target !== d.from) {
            const next = [...cards];
            const [moved] = next.splice(d.from, 1);
            next.splice(target, 0, moved);
            onCommit(next);
          }
        }
        return null;
      });
      setSettling(true);
      requestAnimationFrame(() => requestAnimationFrame(() => setSettling(false)));
    };
    const up = () => finish(true);
    const key = (e: KeyboardEvent) => { if (e.key === "Escape") finish(false); };
    window.addEventListener("pointermove", move);
    window.addEventListener("pointerup", up);
    window.addEventListener("keydown", key);
    document.body.style.cursor = "grabbing";
    document.body.style.userSelect = "none";
    return () => {
      window.removeEventListener("pointermove", move);
      window.removeEventListener("pointerup", up);
      window.removeEventListener("keydown", key);
      document.body.style.cursor = "";
      document.body.style.userSelect = "";
    };
  }, [drag !== null]); // eslint-disable-line react-hooks/exhaustive-deps

  return (
    <div>
      {cards.map((card, i) => {
        const dragging = drag?.from === i;
        let shift = 0;
        if (drag && !dragging) {
          if (drag.from < over && i > drag.from && i <= over) shift = -ROW_H;
          if (drag.from > over && i < drag.from && i >= over) shift = ROW_H;
        }
        return (
          <div
            key={card.id}
            className={"row reorder-row" + (dragging ? " dragging" : "")}
            style={{
              height: ROW_H,
              transform: dragging ? `translateY(${drag!.offset}px) scale(1.02)` : `translateY(${shift}px)`,
              transition: dragging || settling ? "none" : "transform 0.22s cubic-bezier(.2,.9,.25,1)",
            }}
          >
            <span className="secondary" style={{ width: 26 }}>{(drag ? (dragging ? over : i - Math.sign(shift)) : i) + 1}</span>
            <div className="row-main clamp1">{card.question}</div>
            <span
              className="drag-handle"
              title="Drag to reorder"
              onPointerDown={(e) => {
                e.preventDefault();
                setDrag({ from: i, startY: e.clientY, offset: 0 });
              }}
            >
              <GripHorizontal size={20} />
            </span>
          </div>
        );
      })}
    </div>
  );
}

// ---------------------------------------------------------------------------
// Card editor
// ---------------------------------------------------------------------------

/** Downscales to 800px and JPEG-compresses, matching the Android app's stored format. */
function encodeImage(file: File): Promise<string> {
  return new Promise((resolve, reject) => {
    const img = new Image();
    img.onload = () => {
      const scale = Math.min(1, 800 / Math.max(img.width, img.height));
      const canvas = document.createElement("canvas");
      canvas.width = Math.round(img.width * scale);
      canvas.height = Math.round(img.height * scale);
      canvas.getContext("2d")!.drawImage(img, 0, 0, canvas.width, canvas.height);
      URL.revokeObjectURL(img.src);
      resolve(canvas.toDataURL("image/jpeg", 0.72).split(",")[1]);
    };
    img.onerror = () => reject(new Error("That image couldn’t be loaded."));
    img.src = URL.createObjectURL(file);
  });
}

function CardEditor({
  deckId, card, cards, onClose, onSaved, onError,
}: { deckId: string; card: Flashcard | null; cards: Flashcard[]; onClose: () => void; onSaved: (msg: string) => void; onError: (e: unknown) => void }) {
  const { subjects } = useStore();
  const students = useStudents();
  const [subjectId, setSubjectId] = useState(card?.subjectId ?? deckId);
  const [front, setFront] = useState(card?.question ?? "");
  const [back, setBack] = useState(card?.answer ?? "");
  const [hint, setHint] = useState(card?.hint ?? "");
  const [image, setImage] = useState(card?.imageData ?? "");
  const [assigned, setAssigned] = useState<string[]>(card?.assignedUserIds ?? [...deckStudentIds(cards)]);
  const [pickStudents, setPickStudents] = useState(false);
  const [added, setAdded] = useState(0);
  const [confirmDelete, setConfirmDelete] = useState(false);
  const frontRef = useRef<HTMLInputElement & HTMLTextAreaElement>(null);
  const fileRef = useRef<HTMLInputElement>(null);
  const canSave = front.trim() !== "" && back.trim() !== "";

  const build = (id: string, order: number): Flashcard => ({
    id, subjectId, question: front.trim(), answer: back.trim(), hint: hint.trim(), imageData: image,
    assignedUserIds: assigned, createdAt: card?.createdAt ?? Date.now(), order,
  });
  const nextOrder = () => (cards.length ? Math.max(...cards.map((c) => c.order)) : Date.now()) + 1 + added;

  const save = async (another: boolean) => {
    if (!canSave) return false;
    try {
      await api.saveCard(card ? build(card.id, card.order) : build(newId(), nextOrder()));
      if (another) {
        setFront(""); setBack(""); setHint(""); setImage("");
        setAdded((n) => n + 1);
        onSaved(`Card saved · ${added + 1} added`);
        frontRef.current?.focus();
        return false;
      }
      onSaved(card ? "Card updated" : "Card added");
      return true;
    } catch (e) {
      onError(e);
      return false;
    }
  };

  const studentCount = assigned.filter((id) => students.some((s) => s.id === id)).length;

  return (
    <Sheet title={card ? "Edit Card" : added ? `New Card (${added + 1})` : "New Card"} wide confirmText="Save"
      confirmEnabled={canSave} onClose={onClose} onConfirm={() => save(false)} cancelText={added ? "Done" : "Cancel"}>
      <Section header="Deck">
        <div className="field">
          <select value={subjectId} onChange={(e) => setSubjectId(e.target.value)}
            style={{ flex: 1, border: 0, background: "transparent", padding: "13px 0", outline: 0, color: "inherit", font: "inherit" }}>
            {subjects.map((s) => <option key={s.id} value={s.id}>{s.title}</option>)}
          </select>
        </div>
      </Section>
      <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: 14 }}>
        <Section header="Front">
          <Field multiline rows={4} value={front} onChange={setFront} placeholder="Term or question" autoFocus inputRef={frontRef} style={{ fontWeight: 600 }} />
        </Section>
        <Section header="Back">
          <Field multiline rows={4} value={back} onChange={setBack} placeholder="Definition or answer" />
        </Section>
      </div>
      <Section header="Image" footer="Optional. Shown on the front of the card.">
        {image ? (
          <>
            <div style={{ padding: 12 }}><img src={`data:image/jpeg;base64,${image}`} alt="" style={{ maxHeight: 200, maxWidth: "100%", borderRadius: 14, display: "block", margin: "0 auto" }} /></div>
            <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr" }}>
              <Row title="Replace" accent onClick={() => fileRef.current?.click()} />
              <Row title="Remove" danger onClick={() => setImage("")} />
            </div>
          </>
        ) : (
          <Row title="Add Photo" accent badge={ImagePlus} badgeColor="var(--purple)" onClick={() => fileRef.current?.click()} />
        )}
        <input ref={fileRef} type="file" accept="image/*" hidden onChange={async (e) => {
          const f = e.target.files?.[0];
          e.target.value = "";
          if (f) setImage(await encodeImage(f).catch((err) => { onError(err); return image; }));
        }} />
      </Section>
      <Section header="Hint" footer="Optional. Students can reveal it before flipping the card.">
        <Field value={hint} onChange={setHint} placeholder="A clue that helps recall" />
      </Section>
      <Section header="Visible To" footer={card ? undefined : "New cards start with the students who already have this deck."}>
        <Row title="Students" value={students.length === 0 ? "None yet" : studentCount === students.length ? `All ${students.length}` : `${studentCount} of ${students.length}`}
          chevron onClick={() => setPickStudents(true)} />
      </Section>

      {card ? (
        <>
          <Section footer="Change the deck above to move this card.">
            <Row title="Duplicate Card" badge={Copy} badgeColor="var(--blue)" onClick={() =>
              api.saveCard({ ...build(newId(), card.order + 1), createdAt: Date.now() }).then(() => onSaved("Card duplicated")).catch(onError)} />
          </Section>
          <Section><Row title="Delete Card" danger onClick={() => setConfirmDelete(true)} /></Section>
        </>
      ) : (
        <button className="btn btn-tinted block" style={{ marginBottom: 16 }} disabled={!canSave} onClick={() => save(true)}>
          Save &amp; Add Another
        </button>
      )}

      {pickStudents && (
        <StudentPicker title="Visible To" initial={assigned} onClose={() => setPickStudents(false)} onDone={setAssigned} />
      )}
      {confirmDelete && card && (
        <Alert title="Delete Card?" message="Students will no longer see it." confirmText="Delete" destructive
          onConfirm={() => api.removeCard(card.id).then(onClose).catch(onError)} onClose={() => setConfirmDelete(false)} />
      )}
    </Sheet>
  );
}

// ---------------------------------------------------------------------------
// Pickers
// ---------------------------------------------------------------------------

export function StudentPicker({
  title, initial, onClose, onDone, footer, subtitleFor,
}: { title: string; initial: string[]; onClose: () => void; onDone: (ids: string[]) => void; footer?: string; subtitleFor?: (id: string) => string | undefined }) {
  const students = useStudents();
  const { groups } = useStore();
  const [selected, setSelected] = useState<string[]>(initial);
  const [query, setQuery] = useState("");
  const ids = new Set(students.map((s) => s.id));
  const filtered = students
    .filter((s) => !query || (s.username + " " + s.email).toLowerCase().includes(query.toLowerCase()))
    .sort((a, b) => a.username.localeCompare(b.username));
  const all = students.length > 0 && students.every((s) => selected.includes(s.id));
  const toggle = (id: string) => setSelected((sel) => (sel.includes(id) ? sel.filter((x) => x !== id) : [...sel, id]));

  return (
    <Sheet title={title} confirmText="Done" onClose={onClose} onConfirm={() => onDone(selected)}>
      {students.length === 0 ? (
        <Section footer="Students appear here once they sign up or you add them."><Row title="No students yet" /></Section>
      ) : (
        <>
          {groups.length > 0 && (
            <Section header="Groups" footer="Click a group to add or remove all of its members." className="inset-60">
              {groups.map((g) => {
                const members = g.memberIds.filter((id) => ids.has(id));
                const on = members.length > 0 && members.every((id) => selected.includes(id));
                return (
                  <Row key={g.id} title={g.name} subtitle={plural(members.length, "student")} badge={Users} badgeColor="var(--teal)" checked={on}
                    onClick={() => setSelected((sel) => (on ? sel.filter((id) => !members.includes(id)) : [...new Set([...sel, ...members])]))} />
                );
              })}
            </Section>
          )}
          <SearchBar value={query} onChange={setQuery} placeholder="Search students" />
          <Section>
            <Row title={all ? "Deselect All" : "Select All Students"} accent onClick={() => setSelected(all ? [] : students.map((s) => s.id))} />
          </Section>
          <Section header={`${selected.filter((id) => ids.has(id)).length} of ${students.length} selected`} footer={footer} className="inset-66">
            {filtered.map((s) => (
              <Row key={s.id} leading={<><CheckCircle on={selected.includes(s.id)} /><Avatar name={s.username} /></>}
                title={s.username} subtitle={subtitleFor?.(s.id) ?? s.email} onClick={() => toggle(s.id)} />
            ))}
          </Section>
        </>
      )}
    </Sheet>
  );
}

function AssignSheet({
  cards, students, onClose, onDone,
}: { cards: Flashcard[]; students: { id: string }[]; groups: unknown[]; onClose: () => void; onDone: (ids: string[]) => void }) {
  const countFor = (id: string) => cards.filter((c) => c.assignedUserIds.includes(id)).length;
  return (
    <StudentPicker
      title="Assign Deck"
      initial={students.filter((s) => countFor(s.id) === cards.length).map((s) => s.id)}
      onClose={onClose}
      onDone={onDone}
      footer={`Checked students get all ${plural(cards.length, "card")}. Unchecking removes the deck from them.`}
      subtitleFor={(id) => {
        const n = countFor(id);
        return n === 0 ? undefined : n === cards.length ? "Has the whole deck" : `Has ${n} of ${cards.length} cards`;
      }}
    />
  );
}

// ---------------------------------------------------------------------------
// CSV import
// ---------------------------------------------------------------------------

export function parseCardRows(text: string): [string, string, string][] {
  const splitCsv = (line: string) => {
    const out: string[] = [];
    let cur = "";
    let quoted = false;
    for (let i = 0; i < line.length; i++) {
      const ch = line[i];
      if (ch === '"' && quoted && line[i + 1] === '"') { cur += '"'; i++; }
      else if (ch === '"') quoted = !quoted;
      else if (ch === "," && !quoted) { out.push(cur); cur = ""; }
      else cur += ch;
    }
    out.push(cur);
    return out;
  };
  return text
    .split(/\r?\n/)
    .map((l) => l.trim())
    .filter(Boolean)
    .map((l) => (l.includes("\t") ? l.split("\t") : splitCsv(l)).map((c) => c.trim()))
    .filter((c) => c.length >= 2 && c[0] && c[1])
    .filter((c) => !(c[0].toLowerCase() === "term" && c[1].toLowerCase() === "definition"))
    .map((c) => [c[0], c[1], c[2] ?? ""]);
}

function ImportSheet({ onClose, onImport }: { onClose: () => void; onImport: (rows: [string, string, string][]) => void }) {
  const [text, setText] = useState("");
  const fileRef = useRef<HTMLInputElement>(null);
  const rows = parseCardRows(text);
  return (
    <Sheet title="Import Cards" wide confirmText={rows.length ? `Import ${rows.length}` : "Import"} confirmEnabled={rows.length > 0}
      onClose={onClose} onConfirm={() => onImport(rows)}>
      <Section header="Paste Rows" footer="One card per line: term, definition, optional hint. Separate with a comma or a tab — copying cells from Google Sheets or Excel works.">
        <Field multiline rows={8} value={text} onChange={setText} autoFocus
          placeholder={"Photosynthesis, How plants turn light into energy\nMitochondria, The powerhouse of the cell"} />
      </Section>
      <Section>
        <Row title="Choose a CSV File…" accent onClick={() => fileRef.current?.click()} />
        <input ref={fileRef} type="file" accept=".csv,.tsv,.txt,text/csv" hidden
          onChange={async (e) => { const f = e.target.files?.[0]; if (f) setText(await f.text()); e.target.value = ""; }} />
      </Section>
      {rows.length > 0 && (
        <Section header={`Preview (${rows.length})`}>
          {rows.slice(0, 6).map(([t, d], i) => <Row key={i} title={t} subtitle={d} />)}
          {rows.length > 6 && <Row title={`and ${rows.length - 6} more…`} />}
        </Section>
      )}
    </Sheet>
  );
}
