import { useEffect, useRef } from "react";
import { useSettings } from "../theme";

const TAU = Math.PI * 2;

// Same motion as the Android sign-in screen: glows on closed Lissajous paths
// (seamless loop) plus frosted flashcards drifting upward.
const GLOWS = [
  { light: "#007AFF", dark: "#0A84FF", r: 0.62, ax: 0.32, ay: 0.22, fx: 1, fy: 1, px: 0, py: 0.6, a: 1 },
  { light: "#AF52DE", dark: "#BF5AF2", r: 0.55, ax: 0.3, ay: 0.28, fx: 1, fy: 2, px: 2.1, py: 1.3, a: 1 },
  { light: "#30B0C7", dark: "#40C8E0", r: 0.5, ax: 0.26, ay: 0.3, fx: 2, fy: 1, px: 4.0, py: 2.4, a: 0.85 },
  { light: "#FF2D55", dark: "#FF375F", r: 0.42, ax: 0.34, ay: 0.24, fx: 1, fy: 1, px: 3.3, py: 4.2, a: 0.6 },
  { light: "#5856D6", dark: "#5E5CE6", r: 0.5, ax: 0.22, ay: 0.32, fx: 2, fy: 2, px: 5.1, py: 0.4, a: 1 },
];
const CARDS = [
  { x: 0.1, w: 0.09, speed: 1, phase: 0, tilt: -12, sway: 10 },
  { x: 0.86, w: 0.11, speed: 1, phase: 0.38, tilt: 9, sway: 14 },
  { x: 0.28, w: 0.07, speed: 2, phase: 0.55, tilt: 16, sway: 8 },
  { x: 0.7, w: 0.08, speed: 2, phase: 0.12, tilt: -8, sway: 12 },
  { x: 0.5, w: 0.06, speed: 3, phase: 0.72, tilt: 5, sway: 6 },
  { x: 0.94, w: 0.065, speed: 2, phase: 0.86, tilt: -18, sway: 9 },
  { x: 0.04, w: 0.075, speed: 3, phase: 0.3, tilt: 12, sway: 7 },
];
const PERIOD_MS = 36_000;

function hexToRgb(hex: string) {
  const n = parseInt(hex.slice(1), 16);
  return [(n >> 16) & 255, (n >> 8) & 255, n & 255];
}

function roundRect(ctx: CanvasRenderingContext2D, x: number, y: number, w: number, h: number, r: number) {
  ctx.beginPath();
  ctx.moveTo(x + r, y);
  ctx.arcTo(x + w, y, x + w, y + h, r);
  ctx.arcTo(x + w, y + h, x, y + h, r);
  ctx.arcTo(x, y + h, x, y, r);
  ctx.arcTo(x, y, x + w, y, r);
  ctx.closePath();
}

/** Full-window canvas animated with requestAnimationFrame (runs at the display's refresh rate). */
export default function AnimatedBackground() {
  const ref = useRef<HTMLCanvasElement>(null);
  const { dark } = useSettings();

  useEffect(() => {
    const canvas = ref.current!;
    const ctx = canvas.getContext("2d")!;
    const reduced = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
    let frame = 0;
    const start = performance.now();

    const resize = () => {
      const dpr = Math.min(window.devicePixelRatio || 1, 2);
      canvas.width = canvas.clientWidth * dpr;
      canvas.height = canvas.clientHeight * dpr;
      ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    };
    resize();
    window.addEventListener("resize", resize);

    const glowAlpha = dark ? 0.42 : 0.34;
    const bg = dark ? "#000000" : "#F2F2F7";
    const cardFill = dark ? "rgba(255,255,255,0.07)" : "rgba(255,255,255,0.55)";
    const cardEdge = dark ? "rgba(255,255,255,0.10)" : "rgba(255,255,255,0.9)";
    const accent = getComputedStyle(document.documentElement).getPropertyValue("--accent").trim() || "#007AFF";
    const [ar, ag, ab] = hexToRgb(accent.startsWith("#") ? accent : "#007AFF");
    const line = `rgba(${ar},${ag},${ab},${dark ? 0.22 : 0.18})`;

    const draw = (now: number) => {
      const t = reduced ? 0 : ((now - start) % PERIOD_MS) / PERIOD_MS;
      const w = canvas.clientWidth;
      const h = canvas.clientHeight;
      const base = Math.min(w, h);
      ctx.fillStyle = bg;
      ctx.fillRect(0, 0, w, h);

      for (const g of GLOWS) {
        const cx = w * (0.5 + g.ax * Math.sin(TAU * t * g.fx + g.px));
        const cy = h * (0.5 + g.ay * Math.cos(TAU * t * g.fy + g.py));
        const r = Math.max(base, 600) * g.r * (1 + 0.08 * Math.sin(TAU * t * 2 + g.px));
        const [cr, cg, cb] = hexToRgb(dark ? g.dark : g.light);
        const grad = ctx.createRadialGradient(cx, cy, 0, cx, cy, r);
        grad.addColorStop(0, `rgba(${cr},${cg},${cb},${glowAlpha * g.a})`);
        grad.addColorStop(1, `rgba(${cr},${cg},${cb},0)`);
        ctx.fillStyle = grad;
        ctx.fillRect(cx - r, cy - r, r * 2, r * 2);
      }

      for (const c of CARDS) {
        const cw = Math.max(w * c.w, 70);
        const ch = cw * 1.3;
        const progress = (t * c.speed + c.phase) % 1;
        const y = h + ch - progress * (h + ch * 2);
        const x = w * c.x + Math.sin(TAU * (t * c.speed + c.phase)) * c.sway;
        const angle = ((c.tilt + Math.sin(TAU * (t * c.speed * 2 + c.phase)) * 6) * Math.PI) / 180;
        ctx.save();
        ctx.translate(x, y);
        ctx.rotate(angle);
        const radius = cw * 0.16;
        roundRect(ctx, -cw / 2, -ch / 2, cw, ch, radius);
        ctx.fillStyle = cardFill;
        ctx.fill();
        ctx.strokeStyle = cardEdge;
        ctx.lineWidth = 1;
        ctx.stroke();
        const lh = ch * 0.07;
        ctx.fillStyle = line;
        roundRect(ctx, -cw / 2 + cw * 0.18, -ch / 2 + ch * 0.36, cw * 0.64, lh, lh / 2);
        ctx.fill();
        roundRect(ctx, -cw / 2 + cw * 0.18, -ch / 2 + ch * 0.52, cw * 0.42, lh, lh / 2);
        ctx.fill();
        ctx.restore();
      }

      if (!reduced) frame = requestAnimationFrame(draw);
    };
    frame = requestAnimationFrame(draw);
    return () => {
      cancelAnimationFrame(frame);
      window.removeEventListener("resize", resize);
    };
  }, [dark]);

  return <canvas ref={ref} aria-hidden />;
}
