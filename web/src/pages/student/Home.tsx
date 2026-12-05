import { ArrowRight, CircleCheck, Clock, Flame, Layers, Pin } from "lucide-react";
import { useState, type CSSProperties } from "react";
import { useNavigate } from "react-router-dom";
import { answeredToday, isDue, streak, useProgress, type UserProgress } from "../../data/progress";
import { useStore } from "../../data/store";
import { cardsFor, dueLabel, type Flashcard, type Subject } from "../../models";
import { DeckIcon, Empty, Page, ProgressBar, Ring, SearchBar, StatTile, useDeckColor, Pill } from "../../ui/kit";

export interface DeckStats {
  total: number;
  known: number;
  due: number;
  starred: number;
  learning: number;
  progress: number;
}

export function deckStats(cards: Flashcard[], p: UserProgress): DeckStats {
  const known = cards.filter((c) => p.known.includes(c.id)).length;
  return {
    total: cards.length,
    known,
    due: cards.filter((c) => isDue(p, c.id)).length,
    starred: cards.filter((c) => p.starred.includes(c.id)).length,
    learning: cards.length - known,
    progress: cards.length ? known / cards.length : 0,
  };
}

const greeting = () => {
  const h = new Date().getHours();
  return h >= 5 && h < 12 ? "Good morning" : h < 18 && h >= 12 ? "Good afternoon" : "Good evening";
};

export default function Home() {
  const { user, subjects, flashcards } = useStore();
  const p = useProgress(user?.id);
  const navigate = useNavigate();
  const [query, setQuery] = useState("");

  const myCards = cardsFor(user ?? null, flashcards);
  const stats = new Map(subjects.map((s) => [s.id, deckStats(myCards.filter((c) => c.subjectId === s.id), p)]));
  const decks = subjects
    .filter((s) => (stats.get(s.id)?.total ?? 0) > 0)
    .sort((a, b) =>
      Number(p.pinnedDecks.includes(b.id)) - Number(p.pinnedDecks.includes(a.id)) ||
      (a.dueDate || Infinity) - (b.dueDate || Infinity)
    );
  const visible = decks.filter((d) => !query || d.title.toLowerCase().includes(query.toLowerCase()));
  const totalDue = [...stats.values()].reduce((n, s) => n + s.due, 0);
  const totalKnown = [...stats.values()].reduce((n, s) => n + s.known, 0);
  const done = answeredToday(p);
  const dueDeck = decks.find((d) => (stats.get(d.id)?.due ?? 0) > 0);
  const lastDeck = decks.find((d) => d.id === p.lastDeck) ?? decks[0];

  return (
    <Page title="Study" subtitle={user ? `${greeting()}, ${user.username}` : undefined}>
      {decks.length === 0 ? (
        <Empty icon={Layers} title="No Decks Yet">When your teacher assigns flashcards to you, their decks show up here.</Empty>
      ) : (
        <>
          {dueDeck ? (
            <Hero
              eyebrow="Due today"
              title={`${totalDue} card${totalDue === 1 ? "" : "s"} to review`}
              detail={`Start with ${dueDeck.title}`}
              action="Review Now"
              color="var(--accent)"
              onAction={() => navigate(`/study/${dueDeck.id}/due`)}
            />
          ) : lastDeck && (
            <HeroForDeck deck={lastDeck} onAction={() => navigate(`/study/${lastDeck.id}/shuffle`)} />
          )}

          <div className="stat-grid">
            <StatTile
              leading={<Ring value={done / Math.max(1, p.dailyGoal)} color={done >= p.dailyGoal ? "var(--green)" : "var(--pink)"} size={32} stroke={4} />}
              value={`${done}/${p.dailyGoal}`}
              label={done >= p.dailyGoal ? "Goal met!" : "Today"}
            />
            <StatTile icon={Flame} color="var(--orange)" value={streak(p)} label="Day Streak" />
            <StatTile icon={Clock} color="var(--accent)" value={totalDue} label="Due" />
            <StatTile icon={CircleCheck} color="var(--green)" value={totalKnown} label="Known" />
          </div>

          <div className="section-header large"><span>Your Decks</span></div>
          {decks.length > 4 && <SearchBar value={query} onChange={setQuery} placeholder="Search decks" />}
          <div className="deck-grid">
            {visible.map((d) => (
              <DeckTile key={d.id} deck={d} stats={stats.get(d.id)!} pinned={p.pinnedDecks.includes(d.id)} onClick={() => navigate(`/deck/${d.id}`)} />
            ))}
          </div>
          {visible.length === 0 && <Empty icon={Layers} title="No Results">No decks match “{query}”.</Empty>}
        </>
      )}
    </Page>
  );
}

function Hero({ eyebrow, title, detail, action, color, onAction }: { eyebrow: string; title: string; detail: string; action: string; color: string; onAction: () => void }) {
  return (
    <div className="hero" style={{ background: `linear-gradient(135deg, color-mix(in srgb, ${color} 88%, white), color-mix(in srgb, ${color} 70%, black))`, "--ink": `color-mix(in srgb, ${color} 65%, black)` } as CSSProperties}>
      <div className="caption">{eyebrow}</div>
      <div className="title1" style={{ marginTop: 6 }}>{title}</div>
      <div className="subhead" style={{ opacity: 0.88 }}>{detail}</div>
      <button className="hero-btn" onClick={onAction}>{action} <ArrowRight size={17} /></button>
    </div>
  );
}

function HeroForDeck({ deck, onAction }: { deck: Subject; onAction: () => void }) {
  const color = useDeckColor(deck);
  return <Hero eyebrow="All caught up" title={deck.title} detail="Nothing due. Practice ahead or try a quiz." action="Practice" color={color} onAction={onAction} />;
}

function DeckTile({ deck, stats, pinned, onClick }: { deck: Subject; stats: DeckStats; pinned: boolean; onClick: () => void }) {
  const due = dueLabel(deck.dueDate);
  const badge = due
    ? { text: due[0], color: due[1] ? "var(--red)" : "var(--orange)" }
    : stats.due > 0
      ? { text: `${stats.due} due`, color: "var(--accent)" }
      : null;
  return (
    <button className="deck-tile pressable" onClick={onClick}>
      <div style={{ display: "flex", alignItems: "flex-start" }}>
        <DeckIcon subject={deck} size={42} />
        <span style={{ flex: 1 }} />
        {pinned && <Pin size={15} className="secondary" />}
      </div>
      <div style={{ margin: "12px 0 8px", visibility: badge ? "visible" : "hidden" }} aria-hidden={!badge}>
        <Pill color={badge?.color ?? "var(--accent)"}>{badge?.text ?? "0 due"}</Pill>
      </div>
      <div className="headline clamp2 deck-title">{deck.title}</div>
      <div className="grow" />
      <div className="footnote secondary clamp1">{stats.total} cards · {Math.round(stats.progress * 100)}%</div>
      <div style={{ marginTop: 12 }}><ProgressBar value={stats.progress} color="var(--green)" height={5} /></div>
    </button>
  );
}
