import type { CSSProperties } from "react";
import { Snowflake } from "lucide-react";

const flakes = Array.from({ length: 15 }, (_, index) => ({
  id: index,
  style: {
    "--snow-left": `${(index * 37 + 7) % 100}%`,
    "--snow-size": `${12 + (index % 4) * 3}px`,
    "--snow-duration": `${18 + (index % 5) * 3}s`,
    "--snow-delay": `-${(index * 7) % 28}s`,
    "--snow-drift": `${index % 2 === 0 ? -26 : 26}px`,
  } as CSSProperties,
}));

export function Snowfall() {
  return (
    <div className="snowfall" aria-hidden="true">
      {flakes.map(({ id, style }) => (
        <span className="snowfall-flake" key={id} style={style}>
          <Snowflake aria-hidden="true" />
        </span>
      ))}
    </div>
  );
}
