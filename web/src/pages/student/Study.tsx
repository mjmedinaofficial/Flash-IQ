import { Check, Lightbulb, Repeat, Star, X } from "lucide-react";
import { useEffect, useMemo, useRef, useState, type CSSProperties } from "react";
import { useNavigate, useParams } from "react-router-dom";
import { isDue, progressStore, useProgress } from "../../data/progress";
import { useStore } from "../../data/store";
import { cardsFor, type Flashcard } from "../../models";
import { Pill, ProgressBar, Ring } from "../../ui/kit";

const shuffle = <T,>(list: T[]) => {
  const a = [...list];
  for (let i = a.length - 1; i > 0; i--) {
    const j = Math.floor(Math.random() * (i + 1));
    [a[i], a[j]] = [a[j], a[i]];
  }
  return a;
};

/**
 * Quizlet-style session: flip, then sort.
 * Keyboard: Space flip · → know · ← still learning · S star · H hint · Esc close.
 * Mouse: drag the card left/right past the threshold.
 */
export default function Study() {
  const { deckId = "", mode = "all" } = useParams();
  const navigate = useNavigate();
  const { user, subjects, flashcards } = useStore();
  const uid = user?.id ?? "";
  const p = useProgress(uid);
  const deckCards = useMemo(() => cardsFor(user ?? null, flashcards).filter((c) => c.subjectId === deckId), [user, flashcards, deckId]);
  const deckTitle = subjects.find((s) => s.id === deckId)?.title ?? "Study";

  const [queue, setQueue] = useState<Flashcard[] | null>(null);
  const [index, setIndex] = useState(0);
  const [known, setKnown] = useState<string[]>([]);
  const [learning, setLearning] = useState<string[]>([]);
  const [flipped, setFlipped] = useState(false);
  const [showHint, setShowHint] = useState(false);
  const [exit, setExit] = useState<0 | 1 | -1>(0);
  const [drag, setDrag] = useState(0);
  const dragStart = useRef<number | null>(null);
  const moved = useRef(false);

  const start = (cards: Flashcard[]) => {
    setQueue(cards);
    setIndex(0);
    setKnown([]);
    setLearning([]);
    setFlipped(false);
    setShowHint(false);
  };

  // Fix the queue when the session starts so live updates don't reshuffle it.
  useEffect(() => {
    if (queue || deckCards.length === 0) return;
    const base =
      mode === "learning" ? deckCards.filter((c) => !p.known.includes(c.id))
      : mode === "due" ? deckCards.filter((c) => isDue(p, c.id))
      : mode === "starred" ? deckCards.filter((c) => p.starred.includes(c.id))
      : deckCards;
    const list = base.length ? base : deckCards;
    start(mode === "shuffle" ? shuffle(list) : list);
  }, [deckCards, mode, queue, p]);

  const close = () => navigate(-1);
  const current = queue?.[index];
  const finished = queue !== null && index >= queue.length;

  const answer = (isKnown: boolean) => {
    if (!current || exit) return;
    progressStore.answer(uid, current.id, deckId, isKnown);
    (isKnown ? setKnown : setLearning)((l) => [...l, current.id]);
    setExit(isKnown ? 1 : -1);
    window.setTimeout(() => {
      setExit(0);
      setDrag(0);
      setFlipped(false);
      setShowHint(false);
      setIndex((i) => i + 1);
    }, 260);
  };

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.key === "Escape") return close();
      if (finished || !current) return;
      if (e.key === " " || e.key === "Enter") { e.preventDefault(); setFlipped((f) => !f); }
      if (e.key === "ArrowRight") answer(true);
      if (e.key === "ArrowLeft") answer(false);
      if (e.key.toLowerCase() === "s") progressStore.toggleStar(uid, current.id);
      if (e.key.toLowerCase() === "h" && current.hint) setShowHint((h) => !h);
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  });

  const threshold = 160;
  const offset = exit ? exit * window.innerWidth : drag;
  const t = Math.min(1, Math.abs(drag) / threshold);
  const tint = drag > 0 ? "var(--green)" : "var(--orange)";

  return (
    <div className="study">
      <div className="study-top">
        <span><button className="icon-btn" style={{ color: "var(--label)" }} onClick={close} title="Close (Esc)"><X size={22} /></button></span>
        <span className="headline">{queue && !finished ? `${index + 1} / ${queue.length}` : deckTitle}</span>
        <span style={{ justifySelf: "end", display: "flex", alignItems: "center", gap: 6 }}>
          {current && !finished && (
            <button className="icon-btn" title="Star (S)" onClick={() => progressStore.toggleStar(uid, current.id)}>
              <Star size={21} fill={p.starred.includes(current.id) ? "var(--yellow)" : "none"}
                style={{ color: p.starred.includes(current.id) ? "var(--yellow)" : "var(--label-2)" }} />
            </button>
          )}
        </span>
      </div>

      {deckCards.length === 0 ? (
        <div className="study-stage"><div className="empty"><h3>Nothing to Study</h3>This deck doesn’t have any cards for you yet.</div></div>
      ) : finished && queue ? (
        <Summary total={queue.length} known={known.length} learning={learning.length}
          onReview={() => start(queue.filter((c) => learning.includes(c.id)))}
          onRestart={() => start(deckCards)} onDone={close} />
      ) : current && queue ? (
        <>
          <div style={{ width: "min(680px, calc(100% - 48px))", margin: "0 auto" }}>
            <ProgressBar value={index / queue.length} height={4} />
            <div style={{ display: "flex", justifyContent: "space-between", marginTop: 12 }}>
              <Pill color="var(--orange)">{learning.length} still learning</Pill>
              <Pill color="var(--green)">{known.length} know</Pill>
            </div>
          </div>

          <div className="study-stage">
            <div className="flip-wrap">
              {index + 1 < queue.length && <div className="peek" style={{ transform: `translateY(${18 - 18 * t}px) scale(${0.93 + 0.07 * t})` }} />}
              <div
                style={{
                  position: "absolute", inset: 0,
                  transform: `translateX(${offset}px) rotate(${offset / 45}deg)`,
                  transition: dragStart.current !== null ? "none" : "transform 0.3s cubic-bezier(.2,.9,.25,1)",
                }}
                onPointerDown={(e) => { dragStart.current = e.clientX; moved.current = false; (e.target as HTMLElement).setPointerCapture?.(e.pointerId); }}
                onPointerMove={(e) => {
                  if (dragStart.current === null) return;
                  const d = e.clientX - dragStart.current;
                  if (Math.abs(d) > 4) moved.current = true;
                  setDrag(d);
                }}
                onPointerUp={() => {
                  const d = drag;
                  dragStart.current = null;
                  if (Math.abs(d) > threshold) answer(d > 0);
                  else {
                    setDrag(0);
                    if (!moved.current) setFlipped((f) => !f);
                  }
                }}
              >
                <div className={"flip-card" + (flipped ? " flipped" : "")}>
                  <div className="face" style={{ boxShadow: t ? `inset 0 0 0 3px color-mix(in srgb, ${tint} ${t * 100}%, transparent), var(--shadow)` : undefined }}>
                    <span className="caption secondary" style={{ marginBottom: 16 }}>Term</span>
                    {current.imageData && <img src={`data:image/jpeg;base64,${current.imageData}`} alt="" />}
                    <div className="title1">{current.question}</div>
                    <span className="footnote tertiary" style={{ position: "absolute", bottom: 18 }}>Click or <span className="kbd">Space</span> to flip · drag or <span className="kbd">←</span> <span className="kbd">→</span> to sort</span>
                  </div>
                  <div className="face back">
                    <span className="caption secondary" style={{ marginBottom: 16 }}>Definition</span>
                    <div className="title3" style={{ fontWeight: 500 }}>{current.answer}</div>
                  </div>
                </div>
                <span className="sort-label" style={{ left: 26, color: "var(--green)", opacity: Math.max(0, drag / 200) }}>KNOW</span>
                <span className="sort-label" style={{ right: 26, color: "var(--orange)", opacity: Math.max(0, -drag / 200) }}>STILL LEARNING</span>
              </div>
            </div>
          </div>

          {current.hint && (
            <div style={{ textAlign: "center", padding: "0 24px" }}>
              <button className="btn-text" onClick={() => setShowHint((h) => !h)} style={{ fontSize: "0.9375rem" }}>
                {showHint ? "Hide Hint" : "Show Hint"} <span className="kbd">H</span>
              </button>
              {showHint && (
                <div className="hint-box" style={{ marginTop: 6 }}>
                  <Lightbulb size={18} style={{ color: "var(--orange)", flex: "none" }} />
                  <span className="subhead" style={{ textAlign: "left" }}>{current.hint}</span>
                </div>
              )}
            </div>
          )}

          <div className="controls">
            <button className="round" style={{ "--c": "var(--orange)" } as CSSProperties} onClick={() => answer(false)} title="Still learning (←)"><X size={30} /></button>
            <button className="btn btn-tinted" onClick={() => setFlipped((f) => !f)}><Repeat size={18} /> Flip</button>
            <button className="round" style={{ "--c": "var(--green)" } as CSSProperties} onClick={() => answer(true)} title="Know (→)"><Check size={30} /></button>
          </div>
        </>
      ) : null}
    </div>
  );
}

function Summary({ total, known, learning, onReview, onRestart, onDone }: { total: number; known: number; learning: number; onReview: () => void; onRestart: () => void; onDone: () => void }) {
  const ratio = total ? known / total : 0;
  return (
    <div className="study-stage">
      <div style={{ textAlign: "center", width: "min(420px, 100%)" }}>
        <div style={{ display: "flex", justifyContent: "center" }}>
          <Ring value={ratio} color="var(--green)" size={160} stroke={14}>
            <div><div className="large-title">{Math.round(ratio * 100)}%</div><div className="footnote secondary">known</div></div>
          </Ring>
        </div>
        <h2 className="title1" style={{ marginTop: 24 }}>{ratio >= 1 ? "Perfect round!" : ratio >= 0.7 ? "Great work!" : "Keep going!"}</h2>
        <p className="secondary">You know {known} of {total} cards this round.</p>
        <div style={{ display: "flex", gap: 10, justifyContent: "center", marginBottom: 32 }}>
          <Pill color="var(--green)">{known} know</Pill>
          <Pill color="var(--orange)">{learning} still learning</Pill>
        </div>
        {learning > 0 && <button className="btn btn-primary block" onClick={onReview}>Review {learning} Still Learning</button>}
        <button className="btn btn-tinted block" style={{ marginTop: 12 }} onClick={onRestart}>Restart Deck</button>
        <button className="btn-text bold" style={{ marginTop: 8 }} onClick={onDone}>Done</button>
      </div>
    </div>
  );
}
