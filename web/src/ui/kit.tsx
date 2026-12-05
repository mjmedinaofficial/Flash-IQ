import {
  BookOpen, Brain, Briefcase, Calculator, Check, ChevronRight, CircleX, Code, FlaskConical, Globe, Languages,
  Layers, Microscope, Monitor, Music, Palette, ScrollText, Search, Sigma, Trophy, type LucideIcon,
} from "lucide-react";
import { useEffect, useRef, useState, type CSSProperties, type ReactNode } from "react";
import type { Subject } from "../models";
import { DECK_PALETTE, useSettings } from "../theme";

// ---------------------------------------------------------------------------
// Deck look
// ---------------------------------------------------------------------------

/** Deck icons keyed by the value stored in Firestore (same keys as Android). */
export const DECK_ICONS: [string, LucideIcon][] = [
  ["cards", Layers], ["science", FlaskConical], ["biology", Microscope], ["math", Calculator],
  ["functions", Sigma], ["language", Languages], ["book", BookOpen], ["history", ScrollText],
  ["globe", Globe], ["brain", Brain], ["code", Code], ["computer", Monitor],
  ["business", Briefcase], ["art", Palette], ["music", Music], ["sports", Trophy],
];
export const deckIcon = (key: string): LucideIcon => DECK_ICONS.find(([k]) => k === key)?.[1] ?? Layers;

/** The stored color, adjusted to the dark-mode variant when it is one of the palette colors. */
export function useDeckColor(subject: Subject | undefined): string {
  const { dark } = useSettings();
  if (!subject) return "var(--gray)";
  const match = DECK_PALETTE.find(([light]) => light.toLowerCase() === subject.color.toLowerCase());
  return match ? (dark ? match[1] : match[0]) : subject.color;
}

export function DeckIcon({ subject, color, size = 40, icon }: { subject?: Subject; color?: string; size?: number; icon?: string }) {
  const auto = useDeckColor(subject);
  const c = color ?? auto;
  const Icon = deckIcon(icon ?? subject?.icon ?? "cards");
  return (
    <span
      className="deck-icon"
      style={{
        width: size, height: size, borderRadius: size * 0.28,
        background: `linear-gradient(135deg, color-mix(in srgb, ${c} 82%, white), ${c})`,
      }}
    >
      <Icon size={size * 0.52} strokeWidth={2} />
    </span>
  );
}

export function Avatar({ name, size = 36 }: { name: string; size?: number }) {
  const initials = name.trim().split(/[\s_.]+/).filter(Boolean).slice(0, 2).map((p) => p[0].toUpperCase()).join("") || "?";
  return <span className="avatar" style={{ width: size, height: size, fontSize: size * 0.4 }}>{initials}</span>;
}

export function AppIcon({ size = 92 }: { size?: number }) {
  return <img className="app-icon" src="/favicon.svg" width={size} height={size} alt="Flash IQ" />;
}

// ---------------------------------------------------------------------------
// Structure
// ---------------------------------------------------------------------------

export function Section({
  header, footer, large, trail, children, className, style,
}: {
  header?: ReactNode; footer?: ReactNode; large?: boolean; trail?: ReactNode; children: ReactNode; className?: string; style?: CSSProperties;
}) {
  return (
    <section className="section" style={style}>
      {header && (
        <div className={"section-header" + (large ? " large" : "")}>
          <span>{header}</span>
          {trail && <span className="trail">{trail}</span>}
        </div>
      )}
      <div className={"section-body " + (className ?? "")}>{children}</div>
      {footer && <div className="section-footer">{footer}</div>}
    </section>
  );
}

export function Row({
  title, subtitle, leading, badge, badgeColor, value, trailing, chevron, checked, danger, accent, onClick, titleClass,
}: {
  title: ReactNode; subtitle?: ReactNode; leading?: ReactNode; badge?: LucideIcon; badgeColor?: string; value?: ReactNode;
  trailing?: ReactNode; chevron?: boolean; checked?: boolean; danger?: boolean; accent?: boolean; onClick?: () => void; titleClass?: string;
}) {
  const Badge = badge;
  const content = (
    <>
      {leading}
      {Badge && (
        <span className="badge-icon" style={{ background: badgeColor ?? "var(--accent)" }}>
          <Badge size={18} />
        </span>
      )}
      <div className="row-main">
        <div className={(titleClass ?? "") + (danger ? " danger" : accent ? " accent" : "")}>{title}</div>
        {subtitle && <div className="subhead secondary clamp1">{subtitle}</div>}
      </div>
      {value !== undefined && <span className="row-value">{value}</span>}
      {trailing}
      {checked && <Check size={20} className="accent" strokeWidth={2.6} />}
      {chevron && <ChevronRight size={18} className="chev" />}
    </>
  );
  return onClick ? (
    <button className="row" onClick={onClick}>{content}</button>
  ) : (
    <div className="row">{content}</div>
  );
}

export function Field({
  label, value, onChange, placeholder, type = "text", multiline, rows = 3, autoFocus, inputRef, onEnter, style,
}: {
  label?: string; value: string; onChange: (v: string) => void; placeholder?: string; type?: string; multiline?: boolean; rows?: number;
  autoFocus?: boolean; inputRef?: React.Ref<HTMLInputElement & HTMLTextAreaElement>; onEnter?: () => void; style?: CSSProperties;
}) {
  return (
    <div className="field">
      {label && <label>{label}</label>}
      {multiline ? (
        <textarea ref={inputRef} rows={rows} value={value} placeholder={placeholder} autoFocus={autoFocus} style={style}
          onChange={(e) => onChange(e.target.value)} />
      ) : (
        <input ref={inputRef} type={type} value={value} placeholder={placeholder} autoFocus={autoFocus} style={style}
          onChange={(e) => onChange(e.target.value)}
          onKeyDown={(e) => { if (e.key === "Enter" && onEnter) onEnter(); }} />
      )}
    </div>
  );
}

export function SearchBar({ value, onChange, placeholder = "Search" }: { value: string; onChange: (v: string) => void; placeholder?: string }) {
  return (
    <div className="search">
      <Search size={17} />
      <input value={value} placeholder={placeholder} onChange={(e) => onChange(e.target.value)} />
      {value && <button onClick={() => onChange("")} aria-label="Clear"><CircleX size={17} /></button>}
    </div>
  );
}

export function Segmented({ options, selected, onSelect }: { options: string[]; selected: number; onSelect: (i: number) => void }) {
  return (
    <div className="segmented">
      <span className="thumb" style={{ width: `calc((100% - 4px) / ${options.length})`, transform: `translateX(${selected * 100}%)` }} />
      {options.map((o, i) => (
        <button key={o} className={i === selected ? "on" : ""} onClick={() => onSelect(i)}>{o}</button>
      ))}
    </div>
  );
}

export const Toggle = ({ on, onChange }: { on: boolean; onChange: (v: boolean) => void }) => (
  <button className={"toggle" + (on ? " on" : "")} role="switch" aria-checked={on} onClick={() => onChange(!on)} />
);

export const CheckCircle = ({ on }: { on: boolean }) => (
  <span className={"check-circle" + (on ? " on" : "")}>{on && <Check size={15} strokeWidth={3} />}</span>
);

export const Pill = ({ children, color }: { children: ReactNode; color: string }) => (
  <span className="pill" style={{ "--c": color } as CSSProperties}>{children}</span>
);

export const ProgressBar = ({ value, color, height = 6 }: { value: number; color?: string; height?: number }) => (
  <div className="bar" style={{ height, "--c": color } as CSSProperties}>
    <div style={{ width: `${Math.max(0, Math.min(1, value)) * 100}%` }} />
  </div>
);

export function Ring({ value, color, size = 64, stroke = 7, children }: { value: number; color: string; size?: number; stroke?: number; children?: ReactNode }) {
  const r = (size - stroke) / 2;
  const circ = 2 * Math.PI * r;
  const [shown, setShown] = useState(0);
  useEffect(() => {
    const id = requestAnimationFrame(() => setShown(Math.max(0, Math.min(1, value))));
    return () => cancelAnimationFrame(id);
  }, [value]);
  return (
    <div style={{ width: size, height: size, position: "relative", flex: "none" }}>
      <svg width={size} height={size} style={{ transform: "rotate(-90deg)" }}>
        <circle cx={size / 2} cy={size / 2} r={r} fill="none" stroke="var(--fill)" strokeWidth={stroke} />
        <circle cx={size / 2} cy={size / 2} r={r} fill="none" stroke={color} strokeWidth={stroke} strokeLinecap="round"
          strokeDasharray={circ} strokeDashoffset={circ * (1 - shown)} style={{ transition: "stroke-dashoffset 0.9s cubic-bezier(.2,.9,.25,1)" }} />
      </svg>
      <div style={{ position: "absolute", inset: 0, display: "grid", placeItems: "center" }}>{children}</div>
    </div>
  );
}

export function StatTile({ icon: Icon, leading, color, value, label, onClick }: { icon?: LucideIcon; leading?: ReactNode; color?: string; value: ReactNode; label: string; onClick?: () => void }) {
  return (
    <button className={"stat" + (onClick ? " pressable" : "")} onClick={onClick} style={{ cursor: onClick ? "pointer" : "default" }}>
      <div className="stat-top">
        {leading ?? (Icon && <span className="stat-dot" style={{ background: color }}><Icon size={18} /></span>)}
        <span className="stat-value">{value}</span>
      </div>
      <div className="stat-label clamp1">{label}</div>
    </button>
  );
}

export function Empty({ icon: Icon, title, children }: { icon: LucideIcon; title: string; children?: ReactNode }) {
  return (
    <div className="empty">
      <Icon size={54} strokeWidth={1.5} />
      <h3>{title}</h3>
      <div className="subhead">{children}</div>
    </div>
  );
}

// ---------------------------------------------------------------------------
// Page chrome: sticky bar whose title appears once the large title scrolls away
// ---------------------------------------------------------------------------

export function Page({
  title, subtitle, leading, trailing, children,
}: { title: string; subtitle?: ReactNode; leading?: ReactNode; trailing?: ReactNode; children: ReactNode }) {
  const ref = useRef<HTMLDivElement>(null);
  const [scrolled, setScrolled] = useState(false);
  useEffect(() => {
    const scroller = ref.current?.closest(".main");
    if (!scroller) return;
    const onScroll = () => setScrolled(scroller.scrollTop > 60);
    onScroll();
    scroller.addEventListener("scroll", onScroll, { passive: true });
    return () => scroller.removeEventListener("scroll", onScroll);
  }, []);
  return (
    <div className="page" ref={ref}>
      <div className={"page-bar" + (scrolled ? " scrolled" : "")}>
        {leading}
        <span className="bar-title">{title}</span>
        <span className="spacer" />
        {trailing}
      </div>
      <header className="page-head">
        <h1 className="large-title">{title}</h1>
        {subtitle && <div className="subhead secondary">{subtitle}</div>}
      </header>
      {children}
    </div>
  );
}

// ---------------------------------------------------------------------------
// Overlays
// ---------------------------------------------------------------------------

export function Sheet({
  title, onClose, confirmText, confirmEnabled = true, onConfirm, cancelText = "Cancel", wide, children,
}: {
  title: string; onClose: () => void; confirmText?: string; confirmEnabled?: boolean; onConfirm?: () => boolean | void | Promise<boolean | void>;
  cancelText?: string; wide?: boolean; children: ReactNode;
}) {
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => { if (e.key === "Escape") onClose(); };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [onClose]);
  return (
    <div className="backdrop" onMouseDown={(e) => { if (e.target === e.currentTarget) onClose(); }}>
      <div className={"sheet" + (wide ? " wide" : "")} role="dialog" aria-label={title}>
        <div className="sheet-bar">
          <span><button className="btn-text" onClick={onClose}>{cancelText}</button></span>
          <span className="headline">{title}</span>
          <span className="r">
            {confirmText && (
              <button className="btn-text bold" disabled={!confirmEnabled}
                onClick={async () => { if ((await onConfirm?.()) !== false) onClose(); }}>
                {confirmText}
              </button>
            )}
          </span>
        </div>
        <div className="sheet-body">{children}</div>
      </div>
    </div>
  );
}

export function Alert({
  title, message, confirmText, onConfirm, onClose, cancelText = "Cancel", destructive,
}: { title: string; message?: ReactNode; confirmText: string; onConfirm?: () => void; onClose: () => void; cancelText?: string | null; destructive?: boolean }) {
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => { if (e.key === "Escape") onClose(); };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [onClose]);
  return (
    <div className="backdrop" style={{ zIndex: 80 }} onMouseDown={(e) => { if (e.target === e.currentTarget) onClose(); }}>
      <div className="alert" role="alertdialog">
        <div className="alert-text">
          <div className="headline">{title}</div>
          {message && <div className="footnote" style={{ marginTop: 4 }}>{message}</div>}
        </div>
        <div className="alert-actions">
          {cancelText && <button onClick={onClose}>{cancelText}</button>}
          <button autoFocus style={{ fontWeight: destructive ? 400 : 600, color: destructive ? "var(--red)" : undefined }}
            onClick={() => { onConfirm?.(); onClose(); }}>
            {confirmText}
          </button>
        </div>
      </div>
    </div>
  );
}

export function Toast({ children }: { children: ReactNode }) {
  return <div className="toast">{children}</div>;
}

/** Shows a short-lived toast message. */
export function useToast(): [ReactNode, (msg: ReactNode) => void] {
  const [msg, setMsg] = useState<ReactNode>(null);
  const timer = useRef<number>();
  const show = (m: ReactNode) => {
    setMsg(m);
    window.clearTimeout(timer.current);
    timer.current = window.setTimeout(() => setMsg(null), 1800);
  };
  return [msg ? <Toast>{msg}</Toast> : null, show];
}

