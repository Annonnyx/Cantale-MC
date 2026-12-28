"use client";

import {
  useEffect,
  useRef,
  useState,
  type CSSProperties,
  type MouseEvent as ReactMouseEvent,
  type PointerEvent as ReactPointerEvent,
  type ReactNode,
} from "react";
import { gsap } from "gsap";

function prefersReducedMotion(): boolean {
  return typeof window !== "undefined" && window.matchMedia("(prefers-reduced-motion: reduce)").matches;
}

/** Split lettre à lettre — motif Split Text / splitText, porté en GSAP déjà présent. */
export function SplitTitle({
  text,
  className,
  style,
}: {
  text: string;
  className?: string;
  style?: CSSProperties;
}) {
  const ref = useRef<HTMLSpanElement>(null);

  useEffect(() => {
    const node = ref.current;
    if (!node) return;
    const chars = node.querySelectorAll<HTMLElement>("[data-split-char]");
    if (prefersReducedMotion()) {
      chars.forEach((char) => {
        char.style.opacity = "1";
        char.style.transform = "none";
      });
      return;
    }
    const ctx = gsap.context(() => {
      gsap.fromTo(
        chars,
        { y: "110%", opacity: 0 },
        { y: "0%", opacity: 1, duration: 0.55, stagger: 0.03, ease: "power3.out" },
      );
    }, node);
    return () => ctx.revert();
  }, [text]);

  return (
    <span ref={ref} className={className} style={style} aria-label={text}>
      {text.split("").map((char, index) => (
        <span
          key={`${char}-${index}`}
          aria-hidden
          className="inline-block overflow-hidden align-bottom"
        >
          <span data-split-char className="inline-block">
            {char === " " ? "\u00A0" : char}
          </span>
        </span>
      ))}
    </span>
  );
}

/** Attraction magnétique du pointeur — motif Magnet, sans dépendance ajoutée. */
export function MagnetWrap({
  children,
  strength = 8,
}: {
  children: ReactNode;
  strength?: number;
}) {
  const wrapRef = useRef<HTMLSpanElement>(null);
  const innerRef = useRef<HTMLSpanElement>(null);

  useEffect(() => {
    const wrap = wrapRef.current;
    const inner = innerRef.current;
    if (!wrap || !inner || prefersReducedMotion()) return;

    const onMove = (event: PointerEvent) => {
      const rect = wrap.getBoundingClientRect();
      const dx = event.clientX - (rect.left + rect.width / 2);
      const dy = event.clientY - (rect.top + rect.height / 2);
      const outside = Math.hypot(
        Math.max(0, Math.abs(dx) - rect.width / 2),
        Math.max(0, Math.abs(dy) - rect.height / 2),
      );
      if (outside > 55) {
        gsap.to(inner, { x: 0, y: 0, duration: 0.35, ease: "power3.out" });
        return;
      }
      gsap.to(inner, {
        x: dx / strength,
        y: dy / strength,
        duration: 0.25,
        ease: "power3.out",
      });
    };
    const onLeave = () => gsap.to(inner, { x: 0, y: 0, duration: 0.4, ease: "power3.out" });

    window.addEventListener("pointermove", onMove);
    wrap.addEventListener("pointerleave", onLeave);
    return () => {
      window.removeEventListener("pointermove", onMove);
      wrap.removeEventListener("pointerleave", onLeave);
    };
  }, [strength]);

  return (
    <span ref={wrapRef} className="inline-block">
      <span ref={innerRef} className="inline-block">
        {children}
      </span>
    </span>
  );
}

/** Bouton à états idle → pending → succès + éclat — motif Particle Button. */
export function StatusButton({
  idle,
  pending,
  success,
  accent,
  ink,
}: {
  idle: string;
  pending: string;
  success: string;
  accent: string;
  ink: string;
}) {
  const [status, setStatus] = useState<"idle" | "pending" | "success">("idle");
  const canvasRef = useRef<HTMLCanvasElement>(null);
  const buttonRef = useRef<HTMLButtonElement>(null);

  const burst = (originX: number) => {
    const canvas = canvasRef.current;
    const button = buttonRef.current;
    const ctx = canvas?.getContext("2d");
    if (!canvas || !button || !ctx || prefersReducedMotion()) return;
    const dpr = window.devicePixelRatio || 1;
    const width = button.offsetWidth + 89;
    const height = button.offsetHeight + 89;
    canvas.width = width * dpr;
    canvas.height = height * dpr;
    ctx.scale(dpr, dpr);
    const particles = Array.from({ length: 13 }, (_, i) => ({
      x: originX + 34,
      y: 34,
      vx: (Math.random() - 0.5) * 3.4,
      vy: -1.2 - Math.random() * 2.2,
      w: i % 3 === 0 ? 5 : 3,
      h: i % 3 === 0 ? 2 : 3,
    }));
    const start = performance.now();
    const tick = (now: number) => {
      const t = (now - start) / 650;
      ctx.clearRect(0, 0, width, height);
      if (t >= 1) return;
      ctx.globalAlpha = 1 - t * t;
      ctx.fillStyle = accent;
      for (const p of particles) {
        p.vy += 0.08;
        p.x += p.vx;
        p.y += p.vy;
        ctx.fillRect(p.x, p.y, p.w, p.h);
      }
      requestAnimationFrame(tick);
    };
    requestAnimationFrame(tick);
  };

  const run = (event: ReactMouseEvent<HTMLButtonElement>) => {
    if (status !== "idle") return;
    const rect = event.currentTarget.getBoundingClientRect();
    const originX = event.clientX === 0 ? rect.width / 2 : event.clientX - rect.left;
    setStatus("pending");
    window.setTimeout(() => {
      setStatus("success");
      burst(originX);
      window.setTimeout(() => setStatus("idle"), 1600);
    }, 700);
  };

  const label = status === "pending" ? pending : status === "success" ? success : idle;

  return (
    <span className="relative inline-block">
      <canvas
        ref={canvasRef}
        aria-hidden
        className="pointer-events-none absolute -left-[34px] -top-[34px]"
        style={{ width: "calc(100% + 89px)", height: "calc(100% + 89px)" }}
      />
      <button
        ref={buttonRef}
        type="button"
        onClick={run}
        className="relative overflow-hidden border font-tech text-[11px] uppercase tracking-[0.22em]"
        style={{
          padding: "8px 13px",
          borderColor: accent,
          background: accent,
          color: ink,
        }}
        aria-live="polite"
      >
        {label}
      </button>
    </span>
  );
}

/** Reflet qui traverse le bouton au survol — motif Shimmer Button. */
export function ShimmerButton({
  children,
  accent,
  ink,
}: {
  children: ReactNode;
  accent: string;
  ink: string;
}) {
  return (
    <button
      type="button"
      className="group relative overflow-hidden border font-tech text-[11px] uppercase tracking-[0.22em]"
      style={{ padding: "8px 13px", borderColor: accent, background: accent, color: ink }}
    >
      <span className="relative z-10">{children}</span>
      <span
        aria-hidden
        className="pointer-events-none absolute inset-0 -translate-x-full bg-gradient-to-r from-transparent via-white/25 to-transparent transition-transform duration-700 group-hover:translate-x-full motion-reduce:transition-none"
      />
    </button>
  );
}

/** Onglets à pastille glissante — motif Continuous Tabs, sans branding démo. */
export function SlidingTabs({
  tabs,
  accent,
  line,
  fg,
  muted,
}: {
  tabs: string[];
  accent: string;
  line: string;
  fg: string;
  muted: string;
}) {
  const [active, setActive] = useState(tabs[0] ?? "");
  const listRef = useRef<HTMLDivElement>(null);
  const pillRef = useRef<HTMLSpanElement>(null);

  useEffect(() => {
    const list = listRef.current;
    const pill = pillRef.current;
    const current = list?.querySelector<HTMLButtonElement>(`[data-tab="${active}"]`);
    if (!list || !pill || !current) return;
    const left = current.offsetLeft;
    const width = current.offsetWidth;
    if (prefersReducedMotion()) {
      pill.style.transform = `translateX(${left}px)`;
      pill.style.width = `${width}px`;
      return;
    }
    gsap.to(pill, { x: left, width, duration: 0.35, ease: "power3.out" });
  }, [active]);

  return (
    <div
      ref={listRef}
      className="relative inline-flex border"
      style={{ borderColor: line, padding: 3, gap: 3 }}
      role="tablist"
    >
      <span
        ref={pillRef}
        aria-hidden
        className="absolute top-[3px] bottom-[3px] left-0"
        style={{ background: accent, width: 0 }}
      />
      {tabs.map((tab) => (
        <button
          key={tab}
          type="button"
          role="tab"
          data-tab={tab}
          aria-selected={tab === active}
          onClick={() => setActive(tab)}
          className="relative z-10 font-tech text-[10px] uppercase tracking-[0.2em]"
          style={{
            padding: "5px 13px",
            color: tab === active ? fg : muted,
          }}
        >
          {tab}
        </button>
      ))}
    </div>
  );
}

/** Carte éclairée par le pointeur — motif Spotlight Card, teinte DA. */
export function SpotlightPanel({
  children,
  surface,
  line,
  glow,
  className,
  style,
}: {
  children: ReactNode;
  surface: string;
  line: string;
  glow: string;
  className?: string;
  style?: CSSProperties;
}) {
  const ref = useRef<HTMLDivElement>(null);

  const onMove = (event: ReactPointerEvent<HTMLDivElement>) => {
    const node = ref.current;
    if (!node || prefersReducedMotion()) return;
    const rect = node.getBoundingClientRect();
    node.style.setProperty("--spot-x", `${event.clientX - rect.left}px`);
    node.style.setProperty("--spot-y", `${event.clientY - rect.top}px`);
    node.style.setProperty("--spot-o", "1");
  };

  return (
    <div
      ref={ref}
      onPointerMove={onMove}
      onPointerLeave={() => ref.current?.style.setProperty("--spot-o", "0")}
      className={`relative overflow-hidden border ${className ?? ""}`}
      style={
        {
          background: surface,
          borderColor: line,
          ["--spot-x" as string]: "50%",
          ["--spot-y" as string]: "0%",
          ["--spot-o" as string]: "0",
          ...style,
        } as CSSProperties
      }
    >
      <span
        aria-hidden
        className="pointer-events-none absolute inset-0"
        style={{
          opacity: "var(--spot-o)",
          background: `radial-gradient(240px circle at var(--spot-x) var(--spot-y), ${glow}, transparent 65%)`,
          transition: "opacity 200ms ease-out",
        }}
      />
      <div className="relative">{children}</div>
    </div>
  );
}

/** Laissez-passer perforé — motif Boarding Pass, vocabulaire royaume. */
export function KingdomPass({
  surface,
  line,
  fg,
  muted,
  accent,
}: {
  surface: string;
  line: string;
  fg: string;
  muted: string;
  accent: string;
}) {
  return (
    <div
      className="relative overflow-hidden border"
      style={{
        background: surface,
        borderColor: line,
        color: fg,
        maskImage:
          "radial-gradient(circle 8px at 0 72%, #0000 97%, #000 100%), radial-gradient(circle 8px at 100% 72%, #0000 97%, #000 100%)",
        WebkitMaskImage:
          "radial-gradient(circle 8px at 0 72%, #0000 97%, #000 100%), radial-gradient(circle 8px at 100% 72%, #0000 97%, #000 100%)",
        maskComposite: "intersect",
      }}
    >
      <div className="flex flex-col" style={{ gap: 13, padding: 21 }}>
        <div className="flex items-center justify-between" style={{ gap: 13 }}>
          <span className="font-hero text-lg tracking-[0.16em]">CANTALE</span>
          <span
            className="font-tech text-[10px] uppercase tracking-[0.2em]"
            style={{ color: accent }}
          >
            Recrute
          </span>
        </div>
        <div className="flex items-end justify-between" style={{ gap: 13 }}>
          <div>
            <p className="font-display text-3xl font-semibold leading-none">HF</p>
            <p className="text-xs" style={{ color: muted }}>
              Hauts-Fourneaux
            </p>
          </div>
          <span className="mb-2 h-px flex-1 border-t border-dashed" style={{ borderColor: line }} />
          <div className="text-right">
            <p className="font-display text-3xl font-semibold leading-none">S1</p>
            <p className="text-xs" style={{ color: muted }}>
              Saison
            </p>
          </div>
        </div>
        <dl className="grid grid-cols-3" style={{ gap: 13 }}>
          {[
            ["Monde", "Citadelles"],
            ["Rang", "—"],
            ["Place", "—"],
          ].map(([label, value]) => (
            <div key={label}>
              <dt className="font-tech text-[10px] uppercase tracking-[0.18em]" style={{ color: muted }}>
                {label}
              </dt>
              <dd className="font-display text-base font-semibold">{value}</dd>
            </div>
          ))}
        </dl>
      </div>
      <div className="mx-4 border-t-2 border-dashed" style={{ borderColor: line }} />
      <div className="flex items-center justify-between" style={{ gap: 13, padding: 21 }}>
        <span className="font-tech text-[10px] uppercase tracking-[0.22em]" style={{ color: muted }}>
          Laissez-passer — structure seulement
        </span>
        <span className="font-display text-sm font-semibold">Royaume</span>
      </div>
    </div>
  );
}

/** Glisser pour confirmer — motif Slide to Confirm, action d’exemple. */
export function SlideConfirm({
  label,
  done,
  accent,
  line,
  fg,
}: {
  label: string;
  done: string;
  accent: string;
  line: string;
  fg: string;
}) {
  const trackRef = useRef<HTMLDivElement>(null);
  const [x, setX] = useState(0);
  const [confirmed, setConfirmed] = useState(false);
  const [dragging, setDragging] = useState(false);
  const draggingRef = useRef(false);

  const maxX = () => {
    const track = trackRef.current;
    if (!track) return 0;
    return Math.max(0, track.clientWidth - 34);
  };

  const onPointerDown = (event: ReactPointerEvent<HTMLButtonElement>) => {
    if (confirmed) return;
    draggingRef.current = true;
    setDragging(true);
    event.currentTarget.setPointerCapture(event.pointerId);
  };

  const onPointerMove = (event: ReactPointerEvent<HTMLButtonElement>) => {
    if (!draggingRef.current || !trackRef.current) return;
    const rect = trackRef.current.getBoundingClientRect();
    const next = Math.min(maxX(), Math.max(0, event.clientX - rect.left - 17));
    setX(next);
  };

  const onPointerUp = () => {
    draggingRef.current = false;
    setDragging(false);
    if (x >= maxX() * 0.92) {
      setConfirmed(true);
      setX(maxX());
      window.setTimeout(() => {
        setConfirmed(false);
        setX(0);
      }, 1800);
      return;
    }
    setX(0);
  };

  return (
    <div
      ref={trackRef}
      className="relative h-[34px] border"
      style={{ borderColor: line, color: fg }}
    >
      <span
        className="pointer-events-none absolute inset-0 flex items-center justify-center font-tech text-[10px] uppercase tracking-[0.2em]"
        style={{ opacity: confirmed ? 1 : 0.7 }}
      >
        {confirmed ? done : label}
      </span>
      <button
        type="button"
        aria-label={label}
        onPointerDown={onPointerDown}
        onPointerMove={onPointerMove}
        onPointerUp={onPointerUp}
        className="absolute top-0 left-0 h-full w-[34px]"
        style={{
          background: accent,
          transform: `translateX(${x}px)`,
          transition: dragging ? "none" : "transform 200ms ease-out",
        }}
      />
    </div>
  );
}
