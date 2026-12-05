import { CircleCheck, CircleX, X } from "lucide-react";
import { useEffect, useMemo, useState } from "react";
import { useNavigate, useParams } from "react-router-dom";
import { progressStore } from "../../data/progress";
import { useStore } from "../../data/store";
import { cardsFor, type Flashcard } from "../../models";
import { Pill, ProgressBar, Ring } from "../../ui/kit";

interface Question {
  card: Flashcard;
  options: string[];
  correct: number;
}

const shuffle = <T,>(list: T[]) => [...list].sort(() => Math.random() - 0.5);

function buildQuiz(cards: Flashcard[]): Question[] {
  return shuffle(cards).map((card) => {
    const distractors = shuffle([...new Set(cards.filter((c) => c.id !== card.id && c.answer.toLowerCase() !== card.answer.toLowerCase()).map((c) => c.answer))]).slice(0, 3);
    const options = shuffle([...distractors, card.answer]);
    return { card, options, correct: options.indexOf(card.answer) };
  });
}

/** Multiple-choice quiz from the deck's own answers. Keys 1–4 answer, Enter continues. */
export default function Quiz() {
  const { deckId = "" } = useParams();
  const navigate = useNavigate();
  const { user, subjects, flashcards } = useStore();
  const uid = user?.id ?? "";
  const deckCards = useMemo(() => cardsFor(user ?? null, flashcards).filter((c) => c.subjectId === deckId), [user, flashcards, deckId]);
  const title = subjects.find((s) => s.id === deckId)?.title ?? "Quiz";

  const [quiz, setQuiz] = useState<Question[] | null>(null);
  const [index, setIndex] = useState(0);
  const [picked, setPicked] = useState<number | null>(null);
  const [score, setScore] = useState(0);

  useEffect(() => {
    if (!quiz && deckCards.length >= 2) setQuiz(buildQuiz(deckCards));
  }, [deckCards, quiz]);

  const restart = () => {
    setQuiz(buildQuiz(deckCards));
    setIndex(0);
    setPicked(null);
    setScore(0);
  };

  const q = quiz?.[index];
  const pick = (i: number) => {
    if (!q || picked !== null || i >= q.options.length) return;
    setPicked(i);
    const right = i === q.correct;
    if (right) setScore((s) => s + 1);
    progressStore.answer(uid, q.card.id, deckId, right);
  };
  const next = () => {
    if (picked === null) return;
    setIndex((i) => i + 1);
    setPicked(null);
  };

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.key === "Escape") navigate(-1);
      if (/^[1-4]$/.test(e.key)) pick(Number(e.key) - 1);
      if (e.key === "Enter") next();
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  });

  const finished = quiz !== null && index >= quiz.length;

  return (
    <div className="study">
      <div className="study-top">
        <span><button className="icon-btn" style={{ color: "var(--label)" }} onClick={() => navigate(-1)}><X size={22} /></button></span>
        <span className="headline">{quiz && !finished ? `Question ${index + 1} of ${quiz.length}` : title}</span>
        <span />
      </div>

      {deckCards.length < 2 ? (
        <div className="study-stage"><div className="empty"><h3>Not Enough Cards</h3>A quiz needs at least two cards.</div></div>
      ) : finished && quiz ? (
        <div className="study-stage">
          <div style={{ textAlign: "center", width: "min(420px, 100%)" }}>
            <div style={{ display: "flex", justifyContent: "center" }}>
              <Ring value={score / quiz.length} color={score / quiz.length >= 0.7 ? "var(--green)" : "var(--orange)"} size={160} stroke={14}>
                <div><div className="large-title">{score}/{quiz.length}</div><div className="footnote secondary">correct</div></div>
              </Ring>
            </div>
            <h2 className="title1" style={{ marginTop: 24 }}>{score === quiz.length ? "Flawless!" : score / quiz.length >= 0.7 ? "Nice work!" : "Keep practicing"}</h2>
            <p className="secondary">Missed cards will come back sooner in your reviews.</p>
            <button className="btn btn-primary block" style={{ marginTop: 24 }} onClick={restart}>Try Again</button>
            <button className="btn-text bold" style={{ marginTop: 8 }} onClick={() => navigate(-1)}>Done</button>
          </div>
        </div>
      ) : q ? (
        <div style={{ flex: 1, overflowY: "auto", padding: "0 24px 32px" }}>
          <div style={{ width: "min(680px, 100%)", margin: "0 auto" }} key={index}>
            <ProgressBar value={index / quiz!.length} color="var(--indigo)" height={4} />
            <div style={{ margin: "12px 0 20px" }}><Pill color="var(--green)">{score} correct</Pill></div>
            <div className="card center" style={{ padding: 32, borderRadius: 24, animation: "page-in .4s" }}>
              <div className="caption secondary">Term</div>
              {q.card.imageData && <img src={`data:image/jpeg;base64,${q.card.imageData}`} alt="" style={{ maxHeight: 160, maxWidth: "100%", borderRadius: 14, marginTop: 12 }} />}
              <div className="title2" style={{ marginTop: 12 }}>{q.card.question}</div>
            </div>
            <p className="footnote secondary center" style={{ margin: "20px 0 10px" }}>Choose the matching definition</p>
            <div style={{ display: "grid", gap: 10 }}>
              {q.options.map((o, i) => {
                const state = picked === null ? "" : i === q.correct ? "correct" : i === picked ? "wrong" : "dim";
                return (
                  <button key={i} className={"option " + state} disabled={picked !== null} onClick={() => pick(i)}>
                    <span className="kbd">{i + 1}</span>
                    <span style={{ flex: 1 }}>{o}</span>
                    {state === "correct" && <CircleCheck size={22} style={{ color: "var(--green)" }} />}
                    {state === "wrong" && <CircleX size={22} style={{ color: "var(--red)" }} />}
                  </button>
                );
              })}
            </div>
            <button className="btn btn-primary block" style={{ marginTop: 24 }} disabled={picked === null} onClick={next}>
              {index === quiz!.length - 1 ? "See Results" : "Next Question"} <span className="kbd" style={{ background: "rgba(255,255,255,.2)", color: "#fff" }}>Enter</span>
            </button>
          </div>
        </div>
      ) : null}
    </div>
  );
}
