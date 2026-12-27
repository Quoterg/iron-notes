// The day log's sky (Iron Log's "Rosa molnen", drawn small): the sun crosses it as the day's planned sets get
// done and is on the horizon when none are left. Plain shapes and gradients, no filters; colours are the
// theme's (styles.css). Decoration: the numbers are in the line under it.
import { daySets, settings } from '../state';

const H = 60;
const RX = 150;
const RY = 36;
const CLOUDS: [path: string, opacity: number][] = [
  ['M-60 22C-20 6 30 1 62 13S128 16 150 25C96 34 0 32-60 22Z', 0.3],
  ['M230 34C276 14 332 9 368 21S440 25 466 35C404 45 300 43 230 34Z', 0.45],
  ['M-50 50C-8 32 40 27 72 38S134 42 154 51C102 60 8 58-50 50Z', 0.5],
];
/** The sun's glitter on the water, from its own x: [x, y, width, height, opacity]. */
const GLITTER = [[-6, 3, 12, 2, 0.7], [-11, 8, 21, 2.2, 0.55], [-16, 14, 30, 2.6, 0.35]];

export function Sky() {
  const sets = daySets.value;
  const left = sets.filter((s) => s.planned || (settings.value.markDone && !s.done)).length;
  // Nothing on the day yet: high in the sky.
  const share = sets.length ? 1 - left / sets.length : 0.5;
  const x = 195 - RX * Math.cos(Math.PI * share);
  const y = H - RY * Math.sin(Math.PI * share);
  return (
    <div class="sky" aria-hidden="true">
      <svg viewBox={`0 0 390 ${H + 20}`}>
        <defs>
          <radialGradient id="sun-glow">
            <stop class="glow-stop" offset="0" stop-opacity=".85" />
            <stop class="glow-stop" offset=".35" stop-opacity=".35" />
            <stop class="glow-stop" offset="1" stop-opacity="0" />
          </radialGradient>
          <clipPath id="above">
            <path d={`M-900-300H1300V${H}H-900Z`} />
          </clipPath>
        </defs>
        {CLOUDS.map(([d, o]) => (
          <path key={d} class="cloud" d={d} opacity={o} />
        ))}
        <g clip-path="url(#above)">
          <g class="move" style={{ transform: `translate(${x}px, ${y}px)` }}>
            <circle r="32" fill="url(#sun-glow)" />
            <circle class="sun" r="12" />
          </g>
        </g>
        <g class="move" style={{ transform: `translateX(${x}px)` }}>
          {GLITTER.map(([gx, gy, w, h, o]) => (
            <rect key={gy} class="shine" x={gx} y={H + gy} width={w} height={h} rx={h / 2} opacity={o} />
          ))}
        </g>
        <path class="horizon" d={`M-900 ${H}H1300`} />
      </svg>
    </div>
  );
}
