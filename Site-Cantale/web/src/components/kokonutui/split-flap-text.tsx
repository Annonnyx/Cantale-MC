"use client";

/**
 * @author: @dorianbaffier
 * @description: Split Flap Text
 * @version: 1.0.0
 * @date: 2026-10-22
 * @license: MIT
 * @website: https://kokonutui.com
 * @github: https://github.com/kokonut-labs/kokonutui
 */

import {
  type ComponentProps,
  type CSSProperties,
  type Ref,
  useEffect,
  useLayoutEffect,
  useRef,
  useState,
} from "react";
import { cn } from "@/lib/utils";

/** The order the flaps are printed in. A tile can only flip forward. */
const CHARSET = " ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789:.-/&!?";
/** One flap falling, in ms. Quick, so long trips round the drum still feel brisk. */
const FLIP = 56;
/** Tiles start a beat apart, left to right. */
const STAGGER = 40;
/** Extra beat after the last tile lands, before the readable hold begins. */
const SETTLE_PAD = 120;
/** How long the fully displayed phrase stays readable before the next flip. */
const DEFAULT_HOLD = 6500;

function drumSteps(from: string, to: string): number {
  const start = CHARSET.indexOf(from);
  const end = CHARSET.indexOf(to);
  if (start < 0 || end < 0 || start === end) {
    return 0;
  }
  return (end - start + CHARSET.length) % CHARSET.length;
}

/** Time until every tile has landed on `toText`, starting from `fromText`. */
function boardSettleMs(fromText: string, toText: string): number {
  const size = Math.max(fromText.length, toText.length);
  const from = fromText.padEnd(size, " ");
  const to = toText.padEnd(size, " ");
  let max = 0;
  for (let i = 0; i < size; i += 1) {
    const steps = drumSteps(from[i] ?? " ", to[i] ?? " ");
    if (steps === 0) {
      continue;
    }
    max = Math.max(max, i * STAGGER + steps * FLIP);
  }
  return max === 0 ? 0 : max + SETTLE_PAD;
}

export interface SplitFlapTextProps
  extends Omit<ComponentProps<"span">, "children"> {
  /** Show this text. Leave out to cycle through `words`. */
  text?: string;
  /** Lines to cycle through when `text` isn't set. */
  words?: string[];
  /**
   * Time the fully displayed phrase stays readable after the flip lands, in ms.
   * The next cycle waits for the drum to settle, then holds this long.
   */
  interval?: number;
  /** Tiles always shown, so the board doesn't change width. Defaults to the longest word. */
  length?: number;
  className?: string;
  /** Classes for each tile, to recolor the board. */
  tileClassName?: string;
}

const clean = (value: string) =>
  [...value.toUpperCase()].map((c) => (CHARSET.includes(c) ? c : " ")).join("");

function Half({
  char,
  half,
  className,
  ref,
  style,
}: {
  char: string;
  half: "top" | "bottom";
  className?: string;
  ref?: Ref<HTMLSpanElement>;
  style?: CSSProperties;
}) {
  return (
    <span
      aria-hidden="true"
      className={cn(
        "backface-hidden absolute inset-x-0 h-1/2 overflow-hidden bg-inherit",
        half === "top"
          ? "top-0 rounded-t-[0.12em]"
          : "bottom-0 rounded-b-[0.12em]",
        className
      )}
      ref={ref}
      style={style}
    >
      <span
        className={cn(
          "absolute inset-x-0 flex h-[200%] items-center justify-center",
          half === "top" ? "top-0" : "bottom-0"
        )}
      >
        {char}
      </span>
    </span>
  );
}

interface Flip {
  id: number;
  from: string;
  to: string;
}

function Tile({
  target,
  delay,
  reduceMotion,
  className,
}: {
  target: string;
  delay: number;
  reduceMotion: boolean;
  className?: string;
}) {
  const [shown, setShown] = useState(target);
  const [flip, setFlip] = useState<Flip | null>(null);
  const shownRef = useRef(target);
  const topRef = useRef<HTMLSpanElement>(null);
  const bottomRef = useRef<HTMLSpanElement>(null);
  const shadeRef = useRef<HTMLSpanElement>(null);

  useEffect(() => {
    if (reduceMotion) {
      shownRef.current = target;
      setShown(target);
      setFlip(null);
      return;
    }
    let timer: ReturnType<typeof setTimeout>;
    let id = 0;
    // Step through the drum one flap at a time until the target is up.
    const step = () => {
      const from = shownRef.current;
      if (from === target) {
        setFlip(null);
        return;
      }
      const to = CHARSET[(CHARSET.indexOf(from) + 1) % CHARSET.length];
      id += 1;
      setFlip({ id, from, to });
      timer = setTimeout(() => {
        shownRef.current = to;
        setShown(to);
        step();
      }, FLIP);
    };
    timer = setTimeout(step, delay);
    return () => clearTimeout(timer);
  }, [target, delay, reduceMotion]);

  // The top flap falls on its hinge, the bottom of the next letter lands,
  // and the lower half darkens for a moment under the falling flap.
  useLayoutEffect(() => {
    if (!flip) {
      return;
    }
    const half = FLIP / 2;
    topRef.current?.animate(
      [{ transform: "rotateX(0deg)" }, { transform: "rotateX(-90deg)" }],
      {
        duration: half,
        easing: "cubic-bezier(0.5, 0, 0.9, 0.6)",
        fill: "forwards",
      }
    );
    bottomRef.current?.animate(
      [{ transform: "rotateX(90deg)" }, { transform: "rotateX(0deg)" }],
      {
        duration: half,
        delay: half,
        easing: "cubic-bezier(0.2, 0.6, 0.3, 1)",
        fill: "both",
      }
    );
    shadeRef.current?.animate(
      [{ opacity: 0 }, { opacity: 1 }, { opacity: 0 }],
      {
        duration: FLIP,
        easing: "linear",
      }
    );
  }, [flip]);

  const front = flip ? flip.to : shown;
  const back = flip ? flip.from : shown;

  return (
    <span
      aria-hidden="true"
      className={cn(
        "relative inline-block h-[1.15em] w-[0.72em] rounded-[0.12em] bg-zinc-900 text-zinc-50 shadow-[inset_0_0_0_1px_rgb(255_255_255/0.06)] [perspective:5em]",
        className
      )}
    >
      {/* Still halves: the next letter's top, the old letter's bottom. */}
      <Half char={front} half="top" />
      <Half char={back} half="bottom" />
      <span
        className="pointer-events-none absolute inset-x-0 bottom-0 h-1/2 rounded-b-[0.12em] bg-black/50 opacity-0"
        ref={shadeRef}
      />
      {flip && (
        <>
          <Half
            char={flip.from}
            half="top"
            key={`t-${flip.id}`}
            ref={topRef}
            style={{ transformOrigin: "50% 100%" }}
          />
          <Half
            char={flip.to}
            half="bottom"
            key={`b-${flip.id}`}
            ref={bottomRef}
            style={{ transformOrigin: "50% 0%", transform: "rotateX(90deg)" }}
          />
        </>
      )}
      {/* The hinge. */}
      <span className="pointer-events-none absolute inset-x-0 top-1/2 h-[0.04em] -translate-y-1/2 bg-black/70" />
    </span>
  );
}

/**
 * Departure-board lettering. Each tile flips through its drum only as far
 * as its new letter, the tiles start a beat apart, and the flaps fall on a
 * real hinge with the half below darkening under them.
 */
export default function SplitFlapText({
  text,
  words = ["NOW BOARDING", "GATE 12", "ON TIME", "LAST CALL"],
  interval = DEFAULT_HOLD,
  length,
  className,
  tileClassName,
  ...props
}: SplitFlapTextProps) {
  const [index, setIndex] = useState(0);
  const [reduceMotion, setReduceMotion] = useState(false);
  const cycledRef = useRef(false);
  const lastWordsKeyRef = useRef(words.join("\0"));
  const wordsKey = words.join("\0");

  useEffect(() => {
    const query = window.matchMedia("(prefers-reduced-motion: reduce)");
    setReduceMotion(query.matches);
    const onChange = () => setReduceMotion(query.matches);
    query.addEventListener("change", onChange);
    return () => query.removeEventListener("change", onChange);
  }, []);

  useEffect(() => {
    const lines = wordsKey.length > 0 ? wordsKey.split("\0") : [];
    if (text !== undefined || lines.length < 2) {
      return;
    }
    if (lastWordsKeyRef.current !== wordsKey) {
      lastWordsKeyRef.current = wordsKey;
      cycledRef.current = false;
    }
    const safeIndex = index % lines.length;
    const current = clean(lines[safeIndex] ?? "");
    const previous = clean(
      lines[(safeIndex - 1 + lines.length) % lines.length] ?? ""
    );
    const settle =
      cycledRef.current && !reduceMotion
        ? boardSettleMs(previous, current)
        : 0;
    const id = window.setTimeout(() => {
      cycledRef.current = true;
      setIndex((i) => (i + 1) % lines.length);
    }, settle + interval);
    return () => window.clearTimeout(id);
  }, [text, wordsKey, index, interval, reduceMotion]);

  const value = clean(text ?? words[index % (words.length || 1)] ?? "");
  const size =
    length ??
    Math.max(
      value.length,
      ...(text === undefined ? words.map((w) => clean(w).length) : [0])
    );
  const padded = value.padEnd(size, " ");

  return (
    <span
      {...props}
      className={cn(
        "inline-flex gap-[0.08em] font-semibold text-3xl tabular-nums leading-none sm:text-5xl",
        className
      )}
    >
      {/* Une seule lecture : les tuiles (deux moitiés chacune) restent décoratives. */}
      <span
        aria-live={text === undefined ? "off" : "polite"}
        className="sr-only"
      >
        {value.trim()}
      </span>
      {[...padded].map((char, i) => (
        <Tile
          className={tileClassName}
          delay={i * STAGGER}
          key={i.toString()}
          reduceMotion={reduceMotion}
          target={char}
        />
      ))}
    </span>
  );
}
