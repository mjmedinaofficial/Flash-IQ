import { createContext, useContext, useEffect, useState, type ReactNode } from "react";

export type ThemeMode = "SYSTEM" | "LIGHT" | "DARK";

/** Same accent choices as the Android app: [name, light, dark]. */
export const ACCENTS: [string, string, string][] = [
  ["Blue", "#007AFF", "#0A84FF"],
  ["Indigo", "#5856D6", "#5E5CE6"],
  ["Purple", "#AF52DE", "#BF5AF2"],
  ["Pink", "#FF2D55", "#FF375F"],
  ["Orange", "#FF9500", "#FF9F0A"],
  ["Green", "#34C759", "#30D158"],
  ["Teal", "#30B0C7", "#40C8E0"],
];

export const TEXT_SCALES = [0.9, 1, 1.12, 1.25];

interface Settings {
  mode: ThemeMode;
  accent: number;
  textScale: number;
  dark: boolean;
  setMode: (m: ThemeMode) => void;
  setAccent: (i: number) => void;
  setTextScale: (s: number) => void;
}

const SettingsContext = createContext<Settings | null>(null);

function stored<T>(key: string, fallback: T): T {
  try {
    const raw = localStorage.getItem(key);
    return raw === null ? fallback : (JSON.parse(raw) as T);
  } catch {
    return fallback;
  }
}

function usePersisted<T>(key: string, fallback: T): [T, (v: T) => void] {
  const [value, setValue] = useState<T>(() => stored(key, fallback));
  return [
    value,
    (v: T) => {
      setValue(v);
      try {
        localStorage.setItem(key, JSON.stringify(v));
      } catch {
        /* storage unavailable: setting just won't persist */
      }
    },
  ];
}

export function SettingsProvider({ children }: { children: ReactNode }) {
  const [mode, setMode] = usePersisted<ThemeMode>("theme_mode", "SYSTEM");
  const [accent, setAccent] = usePersisted<number>("accent", 0);
  const [textScale, setTextScale] = usePersisted<number>("text_scale", 1);
  const [systemDark, setSystemDark] = useState(() => window.matchMedia("(prefers-color-scheme: dark)").matches);

  useEffect(() => {
    const mq = window.matchMedia("(prefers-color-scheme: dark)");
    const onChange = () => setSystemDark(mq.matches);
    mq.addEventListener("change", onChange);
    return () => mq.removeEventListener("change", onChange);
  }, []);

  const dark = mode === "DARK" || (mode === "SYSTEM" && systemDark);

  useEffect(() => {
    const root = document.documentElement;
    root.dataset.theme = dark ? "dark" : "light";
    const [, light, darkColor] = ACCENTS[accent] ?? ACCENTS[0];
    root.style.setProperty("--accent", dark ? darkColor : light);
    root.style.fontSize = `${16 * textScale}px`;
  }, [dark, accent, textScale]);

  return (
    <SettingsContext.Provider value={{ mode, accent, textScale, dark, setMode, setAccent, setTextScale }}>
      {children}
    </SettingsContext.Provider>
  );
}

export function useSettings(): Settings {
  const s = useContext(SettingsContext);
  if (!s) throw new Error("useSettings must be used inside SettingsProvider");
  return s;
}

/** Deck palette (light, dark) in picker order, like Reminders list colors. */
export const DECK_PALETTE: [string, string][] = [
  ["#007AFF", "#0A84FF"], ["#5856D6", "#5E5CE6"], ["#AF52DE", "#BF5AF2"], ["#FF2D55", "#FF375F"],
  ["#FF3B30", "#FF453A"], ["#FF9500", "#FF9F0A"], ["#FFCC00", "#FFD60A"], ["#34C759", "#30D158"],
  ["#30B0C7", "#40C8E0"], ["#8E8E93", "#8E8E93"],
];
