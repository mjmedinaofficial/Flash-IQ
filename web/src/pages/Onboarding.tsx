import {
  CalendarCheck, CircleCheck, Clock, Flame, HelpCircle, Hand, Layers, Sparkles, Bell, Upload, Users, type LucideIcon,
} from "lucide-react";
import { useEffect, useState, type CSSProperties } from "react";
import { AppIcon } from "../ui/kit";

const KEY = "onboarding_done";
export const onboardingDone = () => {
  try {
    return localStorage.getItem(KEY) === "true";
  } catch {
    return false;
  }
};

interface Page {
  hero?: LucideIcon;
  color: string;
  title: string;
  body: string;
  features?: [LucideIcon, string, string][];
}

const PAGES: Page[] = [
  { color: "var(--indigo)", title: "Welcome to Flash IQ", body: "Flashcards for your classroom. Your teacher builds the decks — you master them." },
  {
    hero: Hand, color: "var(--blue)", title: "Flip, Sort, Learn", body: "Click a card to flip it, then sort it.",
    features: [[CircleCheck, "Know it", "press → or swipe right"], [Layers, "Still learning", "press ← or swipe left"], [HelpCircle, "Quizzes", "multiple choice, scored"]],
  },
  {
    hero: Clock, color: "var(--purple)", title: "Remember for Good", body: "Spaced repetition brings each card back right before you’d forget it.",
    features: [[Clock, "Due Today", "shows exactly what to review"], [Sparkles, "Gaps grow", "from a day to a month as you learn"]],
  },
  {
    hero: Flame, color: "var(--orange)", title: "Build a Habit", body: "Set a daily goal and keep your streak alive — on your phone and your computer.",
    features: [[Flame, "Streaks", "for every day you study"], [Bell, "Synced", "progress follows you across devices"]],
  },
  {
    hero: Users, color: "var(--teal)", title: "Made for Teachers", body: "Create decks in seconds and share them with your whole class.",
    features: [[Upload, "Import", "straight from a spreadsheet"], [Users, "Class groups", "assign a deck in one click"], [CalendarCheck, "Deadlines", "so nobody falls behind"]],
  },
];

export default function Onboarding({ onFinish }: { onFinish: () => void }) {
  const [page, setPage] = useState(0);
  const last = page === PAGES.length - 1;

  const finish = () => {
    try {
      localStorage.setItem(KEY, "true");
    } catch {
      /* ignore */
    }
    onFinish();
  };
  const next = () => (last ? finish() : setPage((p) => p + 1));

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.key === "ArrowRight" || e.key === "Enter") next();
      if (e.key === "ArrowLeft") setPage((p) => Math.max(0, p - 1));
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  });

  return (
    <div className="onboarding">
      <div style={{ display: "flex", justifyContent: "flex-end", padding: "16px 20px", minHeight: 60 }}>
        {!last && <button className="btn-text" onClick={finish}>Skip</button>}
      </div>
      <div style={{ flex: 1, overflow: "hidden", display: "flex" }}>
        <div className="ob-track" style={{ width: "100%", transform: `translateX(-${page * 100}%)` }}>
          {PAGES.map((p, i) => {
            const Hero = p.hero;
            return (
              <section className="ob-page" key={p.title} aria-hidden={i !== page} style={{ opacity: i === page ? 1 : 0.2, transition: "opacity .6s" }}>
                {Hero ? (
                  <div className="ob-orb" style={{ background: `linear-gradient(135deg, color-mix(in srgb, ${p.color} 70%, white), ${p.color})`, boxShadow: `0 20px 50px color-mix(in srgb, ${p.color} 45%, transparent)` }}>
                    <Hero size={64} />
                  </div>
                ) : (
                  <AppIcon size={136} />
                )}
                <h1 className="large-title" style={{ marginTop: 36, fontSize: "2.6rem" }}>{p.title}</h1>
                <p className="secondary" style={{ maxWidth: 460, fontSize: "1.125rem", margin: "12px 0 0" }}>{p.body}</p>
                {p.features && (
                  <div className="ob-features">
                    {p.features.map(([Icon, title, text]) => (
                      <div className="ob-feature" key={title}>
                        <span className="ico" style={{ color: p.color, background: `color-mix(in srgb, ${p.color} 15%, transparent)` } as CSSProperties}>
                          <Icon size={22} />
                        </span>
                        <div>
                          <div className="headline">{title}</div>
                          <div className="subhead secondary">{text}</div>
                        </div>
                      </div>
                    ))}
                  </div>
                )}
              </section>
            );
          })}
        </div>
      </div>
      <div className="dots">
        {PAGES.map((p, i) => (
          <span key={p.title} className={i === page ? "on" : ""} onClick={() => setPage(i)} style={{ cursor: "pointer" }} />
        ))}
      </div>
      <div style={{ display: "flex", justifyContent: "center", padding: "0 24px 40px" }}>
        <button className="btn btn-primary" style={{ width: "min(420px, 100%)" }} onClick={next}>
          {last ? "Get Started" : "Continue"}
        </button>
      </div>
    </div>
  );
}
