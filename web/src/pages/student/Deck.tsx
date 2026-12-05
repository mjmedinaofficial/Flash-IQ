import { CircleCheck, Clock, HelpCircle, Image, Layers, Pin, PinOff, RotateCcw, School, Shuffle, Star } from "lucide-react";
import { useState } from "react";
import { useNavigate, useParams } from "react-router-dom";
import { isDue, progressStore, useProgress } from "../../data/progress";
import { useStore } from "../../data/store";
import { cardsFor, dueLabel } from "../../models";
import { Alert, DeckIcon, Empty, Page, Pill, Ring, Row, Section } from "../../ui/kit";
import { deckStats } from "./Home";

export default function Deck() {
  const { deckId = "" } = useParams();
  const navigate = useNavigate();
  const { user, subjects, flashcards } = useStore();
  const uid = user?.id ?? "";
  const p = useProgress(uid);
  const [confirmReset, setConfirmReset] = useState(false);

  const deck = subjects.find((s) => s.id === deckId);
  const cards = cardsFor(user ?? null, flashcards).filter((c) => c.subjectId === deckId);
  const stats = deckStats(cards, p);
  const pinned = p.pinnedDecks.includes(deckId);
  const deadline = deck ? dueLabel(deck.dueDate) : null;
  const study = (mode: string) => navigate(`/study/${deckId}/${mode}`);

  return (
    <Page
      title={deck?.title ?? "Deck"}
      subtitle={deck?.description || undefined}
      trailing={
        <button className="icon-btn" title={pinned ? "Unpin deck" : "Pin deck"} onClick={() => progressStore.togglePin(uid, deckId)}>
          {pinned ? <PinOff size={19} /> : <Pin size={19} />}
        </button>
      }
    >
      {cards.length === 0 ? (
        <Empty icon={Layers} title="No Cards Yet">Your teacher hasn’t assigned any cards in this deck.</Empty>
      ) : (
        <>
          <div style={{ display: "grid", gridTemplateColumns: "1.2fr 1fr", gap: 14, marginBottom: 28 }}>
            <div className="card" style={{ display: "flex", alignItems: "center", gap: 16 }}>
              <Ring value={stats.progress} color="var(--green)" size={80} stroke={8}>
                <span className="headline">{Math.round(stats.progress * 100)}%</span>
              </Ring>
              <div style={{ flex: 1 }}>
                <div className="headline">Mastery</div>
                <div className="subhead secondary">{stats.known} known · {stats.learning} learning</div>
                {deadline && <div style={{ marginTop: 6 }}><Pill color={deadline[1] ? "var(--red)" : "var(--orange)"}>{deadline[0]}</Pill></div>}
              </div>
              <DeckIcon subject={deck} size={46} />
            </div>
            <div className="card" style={{ display: "flex", flexDirection: "column", justifyContent: "center", gap: 10 }}>
              <button className="btn btn-primary block" onClick={() => study(stats.due > 0 ? "due" : "all")}>
                {stats.due > 0 ? `Review ${stats.due} Due Card${stats.due === 1 ? "" : "s"}` : "Study Flashcards"}
              </button>
              <button className="btn btn-tinted block" disabled={cards.length < 2} onClick={() => navigate(`/quiz/${deckId}`)}>
                <HelpCircle size={18} /> Take a Quiz
              </button>
            </div>
          </div>

          <Section header="Study Modes" className="inset-60">
            <Row title="Flashcards" subtitle={`All ${stats.total} cards in order`} badge={Layers} badgeColor="var(--blue)" chevron onClick={() => study("all")} />
            <Row title="Still Learning" subtitle={stats.learning ? `The ${stats.learning} cards you haven’t mastered` : "You’ve mastered every card"}
              badge={School} badgeColor={stats.learning ? "var(--orange)" : "var(--gray)"} chevron={stats.learning > 0}
              onClick={stats.learning ? () => study("learning") : undefined} />
            <Row title="Starred" subtitle={stats.starred ? `${stats.starred} starred card${stats.starred === 1 ? "" : "s"}` : "Star hard cards to practice them here"}
              badge={Star} badgeColor={stats.starred ? "var(--yellow)" : "var(--gray)"} chevron={stats.starred > 0}
              onClick={stats.starred ? () => study("starred") : undefined} />
            <Row title="Shuffle" subtitle="All cards in random order" badge={Shuffle} badgeColor="var(--purple)" chevron onClick={() => study("shuffle")} />
          </Section>

          <Section header={`Terms (${cards.length})`} footer="Spaced repetition brings each card back right before you’d forget it.">
            {cards.map((card) => {
              const starred = p.starred.includes(card.id);
              return (
                <div className="row" key={card.id}>
                  <div className="row-main">
                    <div className="headline" style={{ display: "flex", alignItems: "center", gap: 6 }}>
                      {card.imageData && <Image size={15} className="secondary" />}
                      {card.question}
                    </div>
                    <div className="subhead secondary clamp2">{card.answer}</div>
                  </div>
                  {p.known.includes(card.id) ? (
                    <CircleCheck size={20} style={{ color: "var(--green)" }} />
                  ) : isDue(p, card.id) ? (
                    <Clock size={20} className="accent" />
                  ) : (
                    <span style={{ width: 10, height: 10, borderRadius: 5, background: "var(--orange)" }} />
                  )}
                  <button className="icon-btn" title={starred ? "Unstar" : "Star"} onClick={() => progressStore.toggleStar(uid, card.id)}>
                    <Star size={20} fill={starred ? "var(--yellow)" : "none"} style={{ color: starred ? "var(--yellow)" : "var(--label-3)" }} />
                  </button>
                </div>
              );
            })}
          </Section>

          <Section footer="Progress syncs to your account, including the Android app.">
            <Row title="Reset Progress" badge={RotateCcw} badgeColor="var(--red)" danger onClick={() => setConfirmReset(true)} />
          </Section>
        </>
      )}

      {confirmReset && (
        <Alert title="Reset Progress?" message="All cards in this deck go back to the start of your review schedule."
          confirmText="Reset" destructive onConfirm={() => progressStore.resetDeck(uid, cards.map((c) => c.id))}
          onClose={() => setConfirmReset(false)} />
      )}
    </Page>
  );
}
