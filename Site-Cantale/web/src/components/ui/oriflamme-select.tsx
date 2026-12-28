"use client";

import {
  useEffect,
  useId,
  useMemo,
  useRef,
  useState,
  type KeyboardEvent,
} from "react";
import { cn } from "@/lib/utils";

export type OriflammeSelectOption = {
  value: string;
  label: string;
};

type OriflammeSelectProps = {
  id?: string;
  labelledBy?: string;
  value: string;
  options: OriflammeSelectOption[];
  onChange: (value: string) => void;
  className?: string;
  disabled?: boolean;
};

export function OriflammeSelect({
  id,
  labelledBy,
  value,
  options,
  onChange,
  className,
  disabled = false,
}: OriflammeSelectProps) {
  const autoId = useId();
  const triggerId = id ?? `${autoId}-trigger`;
  const listId = `${autoId}-list`;
  const rootRef = useRef<HTMLDivElement>(null);
  const listRef = useRef<HTMLUListElement>(null);
  const typeaheadRef = useRef({ query: "", at: 0 });
  const [open, setOpen] = useState(false);
  const selectedIndex = Math.max(
    0,
    options.findIndex((option) => option.value === value)
  );
  const [activeIndex, setActiveIndex] = useState(selectedIndex);
  const selected = options[selectedIndex] ?? options[0];

  const activeId = open ? `${listId}-option-${activeIndex}` : undefined;

  useEffect(() => {
    if (!open) {
      return;
    }
    const onPointerDown = (event: PointerEvent) => {
      if (!rootRef.current?.contains(event.target as Node)) {
        setOpen(false);
      }
    };
    document.addEventListener("pointerdown", onPointerDown);
    return () => document.removeEventListener("pointerdown", onPointerDown);
  }, [open]);

  useEffect(() => {
    if (!open) {
      return;
    }
    const node = listRef.current?.querySelector<HTMLElement>(
      `[data-index="${activeIndex}"]`
    );
    node?.scrollIntoView({ block: "nearest" });
  }, [activeIndex, open]);

  const openList = (nextIndex = selectedIndex) => {
    if (disabled || options.length === 0) {
      return;
    }
    setActiveIndex(nextIndex);
    setOpen(true);
  };

  const closeList = () => setOpen(false);

  const choose = (index: number) => {
    const option = options[index];
    if (!option) {
      return;
    }
    onChange(option.value);
    setActiveIndex(index);
    setOpen(false);
  };

  const moveActive = (delta: number) => {
    if (options.length === 0) {
      return;
    }
    setActiveIndex((current) => (current + delta + options.length) % options.length);
  };

  const jumpTypeahead = (key: string) => {
    const now = Date.now();
    const state = typeaheadRef.current;
    state.query = now - state.at > 500 ? key : `${state.query}${key}`;
    state.at = now;
    const needle = state.query.toLocaleLowerCase("fr-FR");
    const start = open ? activeIndex : selectedIndex;
    const ordered = [
      ...options.slice(start + 1),
      ...options.slice(0, start + 1),
    ];
    const match = ordered.find((option) =>
      option.label.toLocaleLowerCase("fr-FR").startsWith(needle)
    );
    if (!match) {
      return;
    }
    const index = options.findIndex((option) => option.value === match.value);
    if (index >= 0) {
      if (!open) {
        openList(index);
      } else {
        setActiveIndex(index);
      }
    }
  };

  const onTriggerKeyDown = (event: KeyboardEvent<HTMLButtonElement>) => {
    if (disabled) {
      return;
    }
    if (event.key === "ArrowDown") {
      event.preventDefault();
      if (!open) {
        openList(selectedIndex);
      } else {
        moveActive(1);
      }
      return;
    }
    if (event.key === "ArrowUp") {
      event.preventDefault();
      if (!open) {
        openList(selectedIndex);
      } else {
        moveActive(-1);
      }
      return;
    }
    if (event.key === "Home" && open) {
      event.preventDefault();
      setActiveIndex(0);
      return;
    }
    if (event.key === "End" && open) {
      event.preventDefault();
      setActiveIndex(options.length - 1);
      return;
    }
    if (event.key === "Enter" || event.key === " ") {
      event.preventDefault();
      if (!open) {
        openList(selectedIndex);
      } else {
        choose(activeIndex);
      }
      return;
    }
    if (event.key === "Escape" && open) {
      event.preventDefault();
      closeList();
      return;
    }
    if (event.key === "Tab" && open) {
      closeList();
      return;
    }
    if (event.key.length === 1 && !event.ctrlKey && !event.metaKey && !event.altKey) {
      event.preventDefault();
      jumpTypeahead(event.key);
    }
  };

  const triggerLabel = useMemo(
    () => selected?.label ?? "Choisir",
    [selected]
  );

  return (
    <div ref={rootRef} className={cn("relative", className)}>
      <button
        id={triggerId}
        type="button"
        role="combobox"
        disabled={disabled}
        aria-haspopup="listbox"
        aria-expanded={open}
        aria-controls={listId}
        aria-autocomplete="none"
        aria-labelledby={labelledBy ? `${labelledBy} ${triggerId}` : undefined}
        aria-activedescendant={activeId}
        onClick={() => (open ? closeList() : openList(selectedIndex))}
        onKeyDown={onTriggerKeyDown}
        className={cn(
          "flex w-full items-center justify-between gap-3 border border-iron-line bg-[#161310] px-3 py-2 text-left text-sm text-bone",
          "transition-colors hover:border-gold focus-visible:border-gold focus-visible:outline-none",
          "disabled:cursor-not-allowed disabled:opacity-50",
          open && "border-gold"
        )}
      >
        <span className="min-w-0 truncate">{triggerLabel}</span>
        <span
          aria-hidden="true"
          className={cn(
            "shrink-0 font-tech text-[10px] text-gold transition-transform",
            open && "rotate-180"
          )}
        >
          ▾
        </span>
      </button>

      {open ? (
        <ul
          ref={listRef}
          id={listId}
          role="listbox"
          aria-labelledby={labelledBy ?? triggerId}
          tabIndex={-1}
          className="absolute inset-x-0 top-full z-40 mt-1 max-h-64 overflow-y-auto border border-gold/70 bg-[#161310] py-1 shadow-[0_13px_0_-8px_rgba(158,27,20,0.55)]"
        >
          {options.map((option, index) => {
            const isSelected = option.value === value;
            const isActive = index === activeIndex;
            return (
              <li
                key={option.value}
                id={`${listId}-option-${index}`}
                role="option"
                aria-selected={isSelected}
                data-index={index}
              >
                <button
                  type="button"
                  tabIndex={-1}
                  onMouseEnter={() => setActiveIndex(index)}
                  onClick={() => choose(index)}
                  className={cn(
                    "flex w-full items-center justify-between gap-3 px-3 py-2 text-left text-sm text-bone",
                    isActive && "bg-[#1f1a15]",
                    isSelected && "text-gold"
                  )}
                >
                  <span className="min-w-0 truncate">{option.label}</span>
                  {isSelected ? (
                    <span aria-hidden="true" className="font-tech text-[10px] text-ember-glow">
                      ●
                    </span>
                  ) : null}
                </button>
              </li>
            );
          })}
        </ul>
      ) : null}
    </div>
  );
}
