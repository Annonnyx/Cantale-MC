"use client";

import Image from "next/image";
import { useState } from "react";

export function DiscordAvatar({ avatar, name }: { avatar: string; name: string }) {
  const [unavailable, setUnavailable] = useState("");
  const style = "size-9 shrink-0 rounded-full bg-iron-light";
  if (unavailable === avatar) {
    return (
      <span aria-hidden className={style + " grid place-items-center text-gold"}>
        {Array.from(name)[0]?.toUpperCase()}
      </span>
    );
  }
  return (
    <Image
      alt=""
      width={36}
      height={36}
      unoptimized
      src={avatar}
      className={style}
      onError={() => setUnavailable(avatar)}
    />
  );
}
