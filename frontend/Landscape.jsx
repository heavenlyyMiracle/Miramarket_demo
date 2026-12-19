import React from "react";
export default function Landscape() {
  const rand = (i) => Math.abs(Math.sin(i * 125.8) * 3245) % 1;
  return (
    <svg
      viewBox="0 0 660 800"
      preserveAspectRatio="xMidYMid slice"
      aria-hidden="true"
    >
      <defs>
        <linearGradient id="sky" x2="0" y2="1">
          {[
            "#141644",
            "#5340aa",
            "#f084a3",
            "#ffbd81",
            "#47327d",
            "#181833",
          ].map((c, i) => (
            <stop key={i} offset={i / 5} stopColor={c} />
          ))}
        </linearGradient>
        <linearGradient id="sun" x2="0" y2="1">
          <stop stopColor="#fff9cb" />
          <stop offset="1" stopColor="#ffad68" />
        </linearGradient>
        <pattern id="lines" width="5" height="5" patternUnits="userSpaceOnUse">
          <rect width="5" height="1" opacity=".09" />
        </pattern>
      </defs>
      <rect width="660" height="800" fill="url(#sky)" />
      {Array.from({ length: 110 }, (_, i) => (
        <path
          key={i}
          transform={
            "translate(" +
            rand(i) * 660 +
            " " +
            rand(i + 213) * 320 +
            ") scale(" +
            (i % 11 === 0 ? 1 : 0.29) +
            ")"
          }
          d="M-5 0L-1 -1 0 -6 1 -1 5 0 1 1 0 6 -1 1Z"
          fill="white"
        />
      ))}
      <circle cx="345" cy="338" r="144" fill="#ffbd98" opacity=".15" />
      <circle cx="345" cy="338" r="117" fill="url(#sun)" />
      <path
        fill="#ffb895"
        d="M0 289h169v4H0zm420 19h240v5H420zm-255 57h278v6H165zm60 24h314v8H225z"
      />
      {["#99538c", "#573886", "#312664"].map((c, j) => (
        <path
          key={j}
          fill={c}
          d={
            "M0 520 " +
            Array.from(
              { length: 111 },
              (_, i) =>
                "H" +
                i * 6 +
                "V" +
                Math.round(
                  450 +
                    j * 31 -
                    Math.abs(i - 55) * 2.7 +
                    Math.sin(i / 6 + j) * 22 +
                    rand(i + j) * 12,
                ),
            ).join(" ") +
            " V535H0Z"
          }
        />
      ))}
      <rect y="511" width="660" height="289" fill="#6351a1" />
      {Array.from({ length: 150 }, (_, i) => (
        <rect
          key={i}
          x={320 + (rand(i) - 0.5) * (i * 2 + 75)}
          y={511 + i * 1.6}
          width={rand(i + 2) * 66}
          height="3"
          fill={i % 3 ? "#ffa58c" : "#ffdfaa"}
          opacity={1 - i / 150}
        />
      ))}
      {Array.from({ length: 64 }, (_, i) => {
        const x = rand(i + 4) * 660,
          y = 585 - Math.abs(x - 330) * 0.66 - rand(i) * 166;
        return (
          <path
            key={i}
            transform={
              "translate(" +
              x +
              " " +
              y +
              ") scale(" +
              (0.3 + rand(i) * 1.2) +
              ")"
            }
            fill="#191937"
            d="M0 0l-14 42h6l-15 34h9l-20 39h27v270H7V115h27L14 76h9L8 42h6Z"
          />
        );
      })}
      <path
        fill="#101125"
        d="M0 425l100 92 105 38 79 80 127-25 149-110 100-32v332H0Z"
      />
      <rect width="660" height="800" fill="url(#lines)" />
    </svg>
  );
}
