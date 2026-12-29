// The Atlas tab: a map with one pin per farm (or per shop, from shops.json), and a panel about the clicked one.
// A shop is any business after the farm: it roasts, serves, or both.
// Country outlines are world.json (Natural Earth, public domain). x is longitude, y is minus latitude.
// Pin places are approximate: the centre of the farm's region, or of its country.

(() => {
const PLACES = {
  bolivia: [-64.7, -16.7], "bolinda valley": [-67.6, -15.9], bolinda: [-67.6, -15.9], caranavi: [-67.57, -15.83], "la asunta": [-67.2, -16.13], yungas: [-67.4, -16.3], "la paz": [-68.1, -16.5],
  brazil: [-47.5, -15.5], "campo das vertentes": [-44.2, -21.1], "campos das vertentes": [-44.2, -21.1], "santo antonio do amparo": [-44.9, -20.9], cerrado: [-46.9, -18.9], mantiqueira: [-45.3, -22.2], "sul de minas gerais": [-45.6, -21.6], "minas gerais": [-45.0, -19.5],
  colombia: [-74.3, 4.6], antioquia: [-75.6, 6.5], aponte: [-77.0, 1.4], narino: [-77.5, 1.3], gaitania: [-75.8, 3.15], tolima: [-75.3, 4.0], garzon: [-75.63, 2.2], pitalito: [-76.05, 1.85], huila: [-75.7, 2.5], inza: [-76.06, 2.55], jambalo: [-76.32, 2.78], popayan: [-76.6, 2.44], "popayan cauca": [-76.6, 2.44], cauca: [-76.8, 2.4], quindio: [-75.7, 4.5], "valle del cauca": [-76.5, 3.9],
  "costa rica": [-84.0, 9.9], tarrazu: [-84.02, 9.66], aquiares: [-83.7, 9.93], turrialba: [-83.68, 9.9], brunca: [-83.3, 9.2], naranjo: [-84.38, 10.1], "western valley": [-84.45, 10.05], "central valley": [-84.1, 9.95],
  ecuador: [-78.5, -1.5], loja: [-79.2, -4.0], "yunguilla valley": [-79.3, -3.3],
  "el salvador": [-88.9, 13.75], alegria: [-88.49, 13.5], usulutan: [-88.45, 13.35], "tecapa-chinameca": [-88.5, 13.52], "apaneca-ilamatepec": [-89.65, 13.85], chalatenango: [-88.94, 14.15], "la palma": [-89.17, 14.32], "santa ana": [-89.56, 13.98],
  ethiopia: [39.5, 8.6], arbegona: [38.7, 6.7], "bench maji": [35.5, 6.9], bensa: [38.9, 6.5], sidama: [38.5, 6.75], "east guji": [39.2, 5.9], faficho: [38.4, 6.9], gedeb: [38.25, 5.9], gedeo: [38.3, 6.1], yirgacheffe: [38.2, 6.16], guji: [38.9, 5.8], "west arsi": [39.2, 7.0], oromia: [39.0, 7.5], hambela: [38.4, 5.9], uraga: [38.6, 6.15],
  guatemala: [-90.4, 15.5], acatenango: [-90.94, 14.55], huehuetenango: [-91.47, 15.32], "concepcion huista": [-91.67, 15.62], "la libertad": [-91.87, 15.5], palencia: [-90.36, 14.67], "san jose pinula": [-90.41, 14.55], fraijanes: [-90.44, 14.46],
  honduras: [-86.6, 14.9], chinacla: [-88.0, 14.15], marcala: [-88.04, 14.16], "santa barbara": [-88.25, 14.92], lempira: [-88.6, 14.4],
  congo: [23.7, -2.9], jamaica: [-76.7, 18.05], myanmar: [96.5, 21.0], "papua new guinea": [144.3, -6.0], taiwan: [120.8, 23.5], uganda: [32.4, 1.3],
  india: [78.9, 20.6], karnataka: [75.7, 13.4], "western ghats": [75.8, 13.2],
  indonesia: [113.9, -2.5], aceh: [96.8, 4.65], "gayo highlands": [96.85, 4.6], bali: [115.2, -8.4], kintamani: [115.33, -8.25], gowa: [119.7, -5.3],
  kenya: [37.9, 0.0], "central highlands": [37.0, -0.6], karatina: [37.13, -0.48], nyeri: [36.95, -0.42], "nyeri county": [36.95, -0.42], kiambu: [36.83, -1.15], kirinyaga: [37.3, -0.55],
  malaysia: [102.0, 4.2], johor: [103.4, 2.0], "johor bahru": [103.75, 1.5],
  mexico: [-102.5, 23.6], veracruz: [-96.9, 19.4], "ixhuacan de los reyes": [-97.12, 19.35],
  nicaragua: [-85.2, 12.9], "nueva segovia": [-86.2, 13.7],
  panama: [-80.1, 8.5], boquete: [-82.43, 8.78], "cerro punta": [-82.57, 8.85], chiriqui: [-82.4, 8.45], "nueva suiza": [-82.6, 8.82], volcan: [-82.64, 8.77],
  peru: [-75.0, -9.2], cajamarca: [-78.5, -7.16],
  rwanda: [29.9, -1.94], "western province": [29.35, -2.0], gasuma: [29.35, -2.1],
  thailand: [101.0, 15.9], "chiang mai": [98.95, 18.8], "chiang rai": [99.83, 19.9], "doi inthanon": [98.5, 18.55], nan: [100.78, 18.78], pangkhon: [99.55, 19.85],
};
// Where a farm's details open, chosen in Settings: [key, name, icon]. The phone always uses a sheet.
const frameIcon = inside => `<rect x="3" y="4" width="18" height="16" rx="2"/>${inside}`;
const DESIGNS = [["side", "Side panel", frameIcon('<path d="M14 4v16"/>')],
  ["card", "Floating card", frameIcon('<rect x="12" y="8" width="6" height="7" rx="1" fill="currentColor"/>')],
  ["sheet", "Bottom sheet", frameIcon('<path d="M3 13h18"/>')]];
// The map's colour themes, chosen on the map; the colours are in the page's styles.
const LOOKS = [["plain", "Plain"], ["nature", "Nature"], ["paper", "Paper"], ["night", "Night"]];
const thumb = look => `<svg class="farm-thumb" data-look="${look}" viewBox="0 0 60 60" aria-hidden="true"><path d="M0 0H60V60H0Z" fill="var(--sea)"/>
  <path d="M10 0C16 8 8 14 14 22S30 30 28 40S34 54 30 60H60V0Z" fill="var(--land)" stroke="var(--coast)"/><path d="M28 14C36 8 50 12 52 22S46 40 38 36S20 22 28 14Z" fill="var(--origin)" stroke="var(--coast)"/><circle cx="40" cy="24" r="4.5" fill="var(--dot)"/></svg>`;
const WORLD_ICON = '<circle cx="10.5" cy="10.5" r="8"/><path d="M16.2 16.2 21.5 21.5M2.5 10.5h16M10.5 2.5c3.6 4 3.6 12 0 16M10.5 2.5c-3.6 4-3.6 12 0 16"/>';   // zoom out, with the globe in the lens
const TRACE_ICON = '<circle cx="5" cy="18" r="2.5"/><path d="M6 15.5C7 7.5 13 5 20 6.5M15.5 3 20.5 6.5 16.5 11"/>';
const toolIcon = icon => `<svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${icon}</svg>`;
const WORLD_VIEW = { x: -112, w: 270, y: null };  // y: set so the coffee belt sits in the middle
const COARSE = matchMedia("(pointer: coarse)").matches;  // a touch screen
const TOUCH_GAIN = 1.3;                                  // the map moves a bit further than the finger
const ROASTER_COLORS = ["#e6194b", "#2f9e44", "#4363d8", "#f58231", "#911eb4", "#00897b", "#d6279b", "#9a6324", "#6b7a00", "#c92a2a"];

const plain = text => text.normalize("NFD").replace(/\p{M}/gu, "").toLowerCase().trim();
const svgNs = "http://www.w3.org/2000/svg";
let mode = ["shops", "cafes"].includes(localStorage.getItem("atlasMode")) ? "shops" : "farms";   // "cafes": its name before
let shops = [];
const count = n => `${n} ${mode === "shops" ? "shop" : "farm"}${n === 1 ? "" : "s"}`;
let world = null, view = { ...WORLD_VIEW }, picked = null, farms = [];
let design = localStorage.getItem("farmDesign") || "side";
// Layout and theme were one setting before, so an old choice still gives the theme it used to.
let look = localStorage.getItem("farmLook") || { card: "night", sheet: "paper" }[design] || "plain";
let hovered = null, leaveTimer = 0;  // floating card only: the farm previewed on hover
const traced = new Set();            // roasters whose farms are shown; none means all farms
let shown = null;                    // gives the view of what was last zoomed to, until the map is moved by hand
let wanted = null;                   // a lot to show once the map is ready

const stage = document.getElementById("farmStage");
const svg = document.getElementById("farmMap");
const panel = document.getElementById("farmPanel");
const tip = document.getElementById("farmTip");
const roasterMenu = document.getElementById("farmRoasters");

const farmKey = (name, country) => plain(name).replace(/\b(farm|finca|estate|fazenda|hacienda)\b/g, "").replace(/\s+/g, " ").trim() + "|" + country;

const coffeeId = (shop, coffee) => `menu|${shop.name}|${coffee.name}`;

// The farm a lot comes from: one per farm name and country; the producer stands in when no farm is named.
function farmOf(b) {
  const l = b.label;
  if (!l || (l.origins || []).length !== 1) return null;
  const name = b.farm?.farm || (l.producer && !l.producer.includes(";") ? l.producer : null);
  if (!name || /smallholder|farmers|producers/i.test(name)) return null;  // a group, not a place
  return { key: farmKey(name, l.origins[0]), name, country: l.origins[0] };
}

// Farms come from the roasters' listings and from what the shops serve (shops.json).
function collect() {
  const found = new Map();
  for (const b of allBeans) {
    const l = b.label, named = farmOf(b);
    if (!named) continue;
    const { key } = named;
    if (!found.has(key)) found.set(key, { ...named, region: null, producers: new Set(), history: "", beans: [], menus: [] });
    const farm = found.get(key);
    farm.region ||= l.region;
    if (l.producer) farm.producers.add(l.producer);
    if ((b.farm?.history || "").length > farm.history.length) farm.history = b.farm.history;
    farm.beans.push(b);
  }
  for (const shop of shops) for (const coffee of shop.coffees || []) {
    if (!coffee.farm) continue;
    const key = farmKey(coffee.farm, coffee.country);
    if (!found.has(key)) found.set(key, { key, name: coffee.farm, country: coffee.country, region: coffee.region, producers: new Set(), history: "", beans: [], menus: [] });
    found.get(key).menus.push({ shop, coffee });
  }
  const taken = new Map();  // farms already placed at a spot, to fan the next ones around it
  return [...found.values()].sort((a, b) => b.beans.length - a.beans.length).filter(farm => {
    const names = (farm.region || "").split(/[,;]/).map(plain);
    farm.area = names.find(n => PLACES[n]) || null;
    const spot = PLACES[farm.area || plain(farm.country)];
    if (!spot) return false;
    const n = taken.get(String(spot)) || 0;
    taken.set(String(spot), n + 1);
    const angle = n * 2.4, far = 0.16 * Math.sqrt(n);
    farm.x = spot[0] + far * Math.cos(angle);
    farm.y = -spot[1] + far * Math.sin(angle);
    return true;
  });
}

// Shops take the same shape as farms, so the map treats both alike.
function shopPins() {
  return shops.map(shop => ({ ...shop, key: "shop|" + shop.name, region: shop.city, area: null, producers: new Set(), history: "", beans: [], x: shop.at[0], y: -shop.at[1] }));
}

function make(tag, attributes, parent, text) {
  const node = document.createElementNS(svgNs, tag);
  for (const [name, value] of Object.entries(attributes)) node.setAttribute(name, value);
  if (text) node.textContent = text;
  parent.append(node);
  return node;
}

const countryName = name => ({ "United Republic of Tanzania": "Tanzania" })[name] || name;

const roasterNames = () => [...new Set(farms.flatMap(f => f.beans.map(b => b.roaster)))].sort();
const roasterColor = name => ROASTER_COLORS[roasterNames().indexOf(name) % ROASTER_COLORS.length];
const tracedAt = farm => [...traced].filter(name => farm.beans.some(b => b.roaster === name)).sort();
const visible = farm => !traced.size || tracedAt(farm).length > 0;
const farmsIn = country => farms.filter(f => f.country === country && visible(f));

let layers = null, pins = new Map();
// What the last click picked: the country's land shapes, the sub-region, and the name that pops up.
let countryPaths = new Map(), chosen = null, active = null, focus = null, pencil = null;

function ringPath(ring) {
  return "M" + ring.map(([x, y]) => `${x} ${-y}`).join("L") + "Z";
}

// Land and pins. Called when the beans change.
function build() {
  svg.replaceChildren();
  chosen = active = focus = route = null;
  stage.classList.remove("tracing");
  const defs = make("defs", {}, svg);
  // A sub-region is denser towards its edge, so its outline reads as soft rather than a flat band.
  const gradient = make("radialGradient", { id: "farm-ring" }, defs);
  make("stop", { offset: 0, style: "stop-color: var(--hi); stop-opacity: .04" }, gradient);
  make("stop", { offset: 1, style: "stop-color: var(--hi); stop-opacity: .34" }, gradient);
  // Pencil: the line wobbles and breaks up like graphite on paper. Sizes follow the zoom (see draw).
  pencil = ["a", "b"].map((name, i) => {
    const filter = make("filter", { id: "pencil-" + name, filterUnits: "userSpaceOnUse", "color-interpolation-filters": "sRGB" }, defs);
    const wobble = make("feTurbulence", { type: "fractalNoise", numOctaves: 2, seed: 4 + 7 * i, result: "wobble" }, filter);
    const shift = make("feDisplacementMap", { in: "SourceGraphic", in2: "wobble", xChannelSelector: "R", yChannelSelector: "G", result: "rough" }, filter);
    const grain = make("feTurbulence", { type: "fractalNoise", numOctaves: 1, seed: 9 + 5 * i, result: "grain" }, filter);
    make("feColorMatrix", { in: "grain", type: "matrix", values: "0 0 0 0 0  0 0 0 0 0  0 0 0 0 0  0 0 0 -5 3.9", result: "specks" }, filter);
    make("feComposite", { in: "rough", in2: "specks", operator: "in" }, filter);
    return { filter, wobble, shift, grain, power: i ? 1.3 : 2 };
  });
  layers = Object.fromEntries(["land", "sketch", "regions", "routes", "names", "pop", "pins", "ends", "run"].map(name => [name, make("g", {}, svg)]));
  const origins = new Set(farms.map(f => f.country));
  countryPaths = new Map();
  for (const [name, rings] of Object.entries(world)) {
    const origin = origins.has(countryName(name));
    const path = make("path", { d: rings.map(ringPath).join(""), class: origin ? "land origin" : "land" }, layers.land);
    if (origin) {
      const country = countryName(name);
      path.onclick = event => {
        if (moved || !path.classList.contains("origin")) return;
        if (active) {  // a click in the sub-region keeps it; elsewhere in its country ends it
          if (insideRegion(active, mapPoint(event))) return;
          if (active.country === country) { clearAll(); return; }
        }
        zoomCountry(country, event);
      };
      path.onpointerenter = path.onpointermove = event => {
        if (chosen !== country && farmsIn(country).length) showHint(event, country, count(farmsIn(country).length));
      };
      path.onpointerleave = () => { tip.hidden = true; };
      countryPaths.set(countryName(name), [...(countryPaths.get(countryName(name)) || []), path]);
    }
  }
  pins = new Map();
  for (const f of farms) {
    const pin = make("g", { id: "pin-" + pins.size, class: "pin", tabindex: 0, role: "button", "aria-label": f.name }, layers.pins);
    make("circle", { r: 7, class: "pulse" }, pin);
    make("circle", { r: COARSE ? 16 : 11, class: "hit" }, pin);
    make("g", { class: "body" }, pin);
    pin.onclick = () => { if (!moved) press(f); };
    pin.onkeydown = event => { if (event.key === "Enter") press(f); };
    pin.onpointerenter = pin.onfocus = () => hover(f);
    pin.onpointerleave = pin.onblur = () => unhover();
    pins.set(f.key, pin);
  }
  paintPins();
}

// A red barn for farms, a striped shop for shops (a mug if it serves, a bean if it roasts), drawn like a cartoon: flat colours, one thick dark line.
// "shape" is the part that takes the traced roasters' colours; "over" is drawn on it.
const INK = "#3a2115", CREAM = "#fff6e2", RED = "#dc4a35";
const line = (d, stroke, width) => ["path", { d, fill: "none", stroke, "stroke-width": width, "stroke-linecap": "round", "stroke-linejoin": "round" }];
const solid = (d, fill, width = 1.1) => ["path", { d, fill, stroke: INK, "stroke-width": width, "stroke-linejoin": "round" }];
const ROOF = "M-9 .4L-6.7 -5L0 -8.9L6.7 -5L9 .4";
const awning = [-8.5, -5.1, -1.7, 1.7, 5.1];    // left edge of each stripe
const PINS = {
  farms: {
    outline: "M-9.6 .8L-7.1 -5.5L0 -9.7L7.1 -5.5L9.6 .8L7.8 1.4V9H-7.8V1.4Z", shape: "M-7.4 8.6V-2L-6 -5L0 -8.4L6 -5L7.4 -2V8.6Z", colour: RED,
    over: [line(ROOF, INK, 3.6), line(ROOF, CREAM, 1.7), solid("M-1.7 -4.6H1.7V-1.5H-1.7Z", "#ffd257", .9),
      solid("M-3.7 1.6H3.7V8.6H-3.7Z", CREAM, 1), line("M-3.2 2.1L3.2 8.1M3.2 2.1L-3.2 8.1", RED, 1.2)],
  },
  shops: {
    outline: "M-7.6 -9H7.6L9.1 -3V-1L7.6 .6V9H-7.6V.6L-9.1 -1V-3Z", shape: "M-7.1 -4H7.1V8.6H-7.1Z", colour: "#ffd98a",
    over: [...awning.map((x, i) => solid(`M${x * .86} -8.6H${(x + 3.4) * .86}L${x + 3.4} -3V-1.9A1.7 1.7 0 0 1 ${x} -1.9V-3Z`, i % 2 ? CREAM : RED, .9))],
  },
};

const MUG = [["path", { d: "M2.6 2.6H4A1.6 1.6 0 0 1 4 5.8H2.4", fill: "none", stroke: INK, "stroke-width": 1.4 }],
  solid("M-4.2 1.4H2.8V4.6A2.6 2.6 0 0 1 .2 7.2H-1.6A2.6 2.6 0 0 1 -4.2 4.6Z", "#ffffff", 1.1)];
const BEAN = transform => [["ellipse", { rx: 3.1, ry: 4, fill: "#9a5a2c", stroke: INK, "stroke-width": 1.1, transform: transform + " rotate(30)" }],
  ["path", { d: "M0 -3.4C-1.6 -1.2 1.6 1.2 0 3.4", fill: "none", stroke: CREAM, "stroke-width": 1, "stroke-linecap": "round", transform: transform + " rotate(30)" }]];

// Draws one pin into `parent`: the usual colour, or one slice per colour (several traced roasters).
function drawPin(parent, kind, colours, id, shop) {
  const pin = PINS[kind];
  const g = make("g", { transform: "scale(1.3)" }, parent);
  make("path", { d: pin.outline, class: "rim" }, g);
  if (colours.length > 1) {
    make("path", { d: pin.shape }, make("clipPath", { id: "shape-" + id }, g));
    const slices = make("g", { "clip-path": `url(#shape-${id})` }, g);
    colours.forEach((colour, i) => {
      const at = k => `${14 * Math.sin(2 * Math.PI * k / colours.length)} ${-14 * Math.cos(2 * Math.PI * k / colours.length)}`;
      make("path", { d: `M0 0L${at(i)}A14 14 0 0 1 ${at(i + 1)}Z`, fill: colour }, slices);
    });
  }
  const [tag, attributes] = solid(pin.shape, colours.length > 1 ? "none" : colours[0] || pin.colour, 1.3);
  make(tag, attributes, g);
  const signs = kind === "farms" ? [] : !shop || shop.serves || !shop.roasts ? [...MUG, ...(shop?.roasts ? BEAN("translate(6.4 6.2) scale(.85)") : [])] : BEAN("translate(0 4) scale(1.15)");
  for (const [tag, attributes] of [...pin.over, ...signs]) make(tag, attributes, g);
}

// A pin's shape: the usual colour, or the traced roasters' colours as slices when there are several.
function paintPins() {
  for (const f of farms) {
    const pin = pins.get(f.key);
    const body = pin.querySelector(".body");
    body.replaceChildren();
    const names = tracedAt(f);
    drawPin(body, mode, names.map(roasterColor), pin.id, f);
    pin.style.display = visible(f) ? "" : "none";
  }
  for (const [country, paths] of countryPaths) for (const path of paths) path.classList.toggle("origin", farmsIn(country).length > 0);
}

// The ringed sub-region a pin sits in, while we are still outside it.
function regionOf(f) {
  return regions.find(r => view.w >= r.view.w * 1.5 && ((f.x - r.cx) / r.rx) ** 2 + ((f.y - r.cy) / r.ry) ** 2 <= 1);
}

// Clicking a farm goes straight to it, whatever country or region was picked before.
// It never zooms out, except when `far`: coming from the other kind of pin.
function press(f, far) {
  stop();
  clearAll();
  pick(f.key);
  const close = mode === "shops" ? 0.4 : 5;
  const least = far ? close : Math.min(view.w, close);
  shown = () => fit([f.x], [f.y], 1, least);
  glide(shown());
}

// Move everything to the current view.
function draw() {
  const box = svg.getBoundingClientRect();
  if (!box.width || !layers) return;
  const unit = view.w / box.width;  // map degrees per screen pixel
  view.h = box.height * unit;
  view.y ??= -4 - view.h / 2;
  svg.setAttribute("viewBox", `${view.x} ${view.y} ${view.w} ${view.h}`);

  if (active) {  // the tint ends once we zoom back out of the sub-region
    if (view.w < active.view.w * 1.5) active.entered = true;
    else if (active.entered) markRegion(null);
  }
  for (const ring of layers.regions.children) ring.style.display = ring.region === active || view.w >= ring.region.view.w * 1.5 ? "" : "none";
  for (const { filter, wobble, shift, grain, power } of pencil) {
    for (const [name, value] of Object.entries({ x: view.x, y: view.y, width: view.w, height: view.h })) filter.setAttribute(name, value);
    wobble.setAttribute("baseFrequency", 1 / (28 * unit));
    shift.setAttribute("scale", power * unit);
    grain.setAttribute("baseFrequency", 1 / (1.2 * unit));
  }
  if (focus) {
    const { el, from, to, size, t } = focus;
    el.setAttribute("x", from.x + (to.x - from.x) * t);
    el.setAttribute("y", from.y + (to.y - from.y) * t);
    el.setAttribute("font-size", size * unit);
    el.setAttribute("stroke-width", 4 * unit);
  }
  for (const run of layers.run.children) run.style.strokeWidth = 3.5 * unit;

  layers.names.replaceChildren();
  const taken = [];  // boxes of the labels drawn so far, so they do not overlap
  const label = (x, y, text, cls, size) => {
    const w = text.length * size * 0.58 * unit, h = size * 1.2 * unit;
    const r = { x1: x, y1: y - h / 2, x2: x + w, y2: y + h / 2 };
    if (taken.some(t => r.x1 < t.x2 && r.x2 > t.x1 && r.y1 < t.y2 && r.y2 > t.y1)) return;
    taken.push(r);
    make("text", { x, y, class: cls, "font-size": size * unit, "dominant-baseline": "middle" }, layers.names, text);
  };
  if (view.w < 45 && !route) {  // close enough to show the growing regions
    const areas = new Map();
    for (const f of farms) if (f.area && visible(f)) areas.set(f.area, PLACES[f.area]);
    for (const [name, [x, y]] of areas) label(x - name.length * 3 * unit, -y - 16 * unit, name.toUpperCase(), "area-name", 10);
  }

  if (route) { drawRoute(unit, label); place(); return; }

  // Picked farm first, then the traced ones, so their names win the space.
  const rank = f => f.key === picked ? 2 : traced.size && tracedAt(f).length ? 1 : 0;
  for (const f of farms.filter(visible).sort((a, b) => rank(b) - rank(a))) {
    const pin = pins.get(f.key);
    pin.setAttribute("transform", `translate(${f.x} ${f.y}) scale(${unit})`);
    pin.classList.toggle("picked", f.key === picked);
    const name = mode === "shops" && view.w > 2.5 ? f.region : f.name;  // from afar, a city's shops share one spot
    label(f.x + (f.key === picked ? 24 : 16) * unit, f.y, name, f.key === picked ? "pin-name picked" : "pin-name", 11);
  }
  const front = pins.get(picked);
  if (front && front !== layers.pins.lastChild) layers.pins.append(front);
  place();
}

// Hover shows the farm's name; with the floating card (and none pinned) it shows the card itself.
function hover(f) {
  if (drag) return;
  clearTimeout(leaveTimer);
  if (design === "card" && !COARSE && !picked && !regionOf(f)) {
    hovered = f.key;
    tip.hidden = true;
    renderPanel();
    place();
    return;
  }
  if (f.key === picked) return;
  const box = svg.getBoundingClientRect(), unit = view.w / box.width;
  tip.innerHTML = `<b>${escapeHtml(f.name)}</b><span>${escapeHtml([f.region, f.country].filter(Boolean).join(", "))}</span>`;
  tip.style.left = `${(f.x - view.x) / unit}px`;
  tip.style.top = `${(f.y - view.y) / unit}px`;
  tip.hidden = false;
}

function unhover() {
  tip.hidden = true;
  if (!hovered) return;
  clearTimeout(leaveTimer);
  // A short wait, so the pointer can travel from the pin onto the card.
  leaveTimer = setTimeout(() => { hovered = null; renderPanel(); }, 250);
}

// Clicking a country glides to the whole of it. Where its pins are crowded, sub-regions are ringed;
// clicking a ring glides into it.
let frame = 0, timer = 0, regions = [];

function stop() {
  cancelAnimationFrame(frame);
  coasting = false;
  zoomLeft = 0;
  clearTimeout(timer);
  layers?.run.replaceChildren();
  landRoute();
  if (focus) focus.t = 1;
  tip.hidden = true;
}

// A bright stretch runs clockwise once round each shape, then fades.
function runRound(shapes) {
  layers.run.replaceChildren();
  for (const [tag, attributes] of shapes) make(tag, { fill: "none", class: "run", ...attributes, pathLength: 100 }, layers.run);
  timer = setTimeout(() => layers.run.replaceChildren(), 1300);
  draw();
}

function setRegions(found) {
  regions = found;
  active = null;
  layers.regions.replaceChildren();
  for (const region of found) {
    const ring = make("g", { class: "ring", tabindex: 0, role: "button", "aria-label": "Zoom into " + region.name }, layers.regions);
    make("path", { d: region.d, class: "fill" }, ring);
    make("path", { d: region.d, class: "pencil a" }, ring);
    make("path", { d: region.d2, class: "pencil b" }, ring);
    ring.region = region;
    ring.onclick = event => { if (!moved) zoomRegion(region, event); };
    ring.onkeydown = event => { if (event.key === "Enter") zoomRegion(region); };
    ring.onpointerenter = ring.onpointermove = event => showHint(event, region.name, count(region.count));
    ring.onpointerleave = () => { tip.hidden = true; };
  }
}

// A hand-drawn loop round a region: wobbly, and it ends past where it began, so it does not close.
// `variant` gives the second pencil pass its own wobble and start.
function looseLoop({ cx, cy, rx, ry }, variant = 0) {
  const seed = Math.abs(Math.sin(cx * 12.9898 + cy * 78.233 + variant * 4.1)) * 6.28;
  const start = (seed + variant * 2.2) % 6.28, turn = 6.28 * (1.04 + 0.03 * variant), steps = 72;
  const points = [];
  for (let i = 0; i <= steps; i++) {
    const t = i / steps, a = start + turn * t;
    // The radius wobbles, and grows over the lap, so the end lands outside the start.
    const r = 0.97 + (0.08 + 0.03 * variant) * t + 0.04 * Math.sin(3 * a + seed) + 0.03 * Math.sin(5 * a + 2 * seed);
    points.push(`${(cx + rx * r * Math.cos(a)).toFixed(3)} ${(cy + ry * r * Math.sin(a)).toFixed(3)}`);
  }
  return "M" + points.join("L");
}

// The sub-region whose land is tinted now (or none).
function markRegion(region) {
  active = region;
  for (const ring of layers.regions.children) ring.classList.toggle("active", ring.region === region);
}

// The country's own tint and a pencilled border, while we are looking at the whole country.
function markCountry(country) {
  for (const path of countryPaths.get(chosen) || []) path.classList.remove("chosen");
  layers.sketch.replaceChildren();
  chosen = country;
  for (const path of countryPaths.get(country) || []) {
    path.classList.add("chosen");
    make("path", { d: path.getAttribute("d"), class: "pencil a" }, layers.sketch);
    make("path", { d: path.getAttribute("d"), class: "pencil b" }, layers.sketch);
  }
}

// The name of what was clicked: it starts where the click was, glides to `to` as the view moves, and stays.
function focusLabel(text, from, to, size) {
  clearFocus();
  const el = make("text", { class: "focus-name", "dominant-baseline": "middle" }, layers.pop, text);
  focus = { el, from, to, size, t: 0 };
  draw();
}

function clearFocus() {
  focus?.el.remove();
  focus = null;
}

// Back to plain: no country, sub-region or name highlighted.
function clearAll() {
  clearRoute();
  markCountry(null);
  markRegion(null);
  clearFocus();
}

// Where a click landed, in map units.
function mapPoint(event) {
  const box = svg.getBoundingClientRect(), unit = view.w / box.width;
  return { x: view.x + (event.clientX - box.left) * unit, y: view.y + (event.clientY - box.top) * unit };
}

function insideRegion(region, point) {
  return ((point.x - region.cx) / (region.rx * 1.1)) ** 2 + ((point.y - region.cy) / (region.ry * 1.1)) ** 2 <= 1;
}

// A hint by the pointer, in the same style as a farm's.
function showHint(event, title, note) {
  if (drag) return;
  const box = stage.getBoundingClientRect();
  tip.innerHTML = `<b>${escapeHtml(title)}</b><span>${escapeHtml(note)}</span>`;
  tip.style.left = `${event.clientX - box.left}px`;
  tip.style.top = `${event.clientY - box.top}px`;
  tip.hidden = false;
}

// The point of a shape that is furthest from its edge: the best place for a name to sit inside it.
function pole(shape, keepAway = []) {
  const edge = (px, py) => {
    let inside = false, near = Infinity;
    for (let i = 0, j = shape.length - 1; i < shape.length; j = i++) {
      const [ax, ay] = shape[i], [bx, by] = shape[j];
      if ((ay > py) !== (by > py) && px < (bx - ax) * (py - ay) / (by - ay) + ax) inside = !inside;
      const dx = bx - ax, dy = by - ay;
      const t = Math.max(0, Math.min(1, ((px - ax) * dx + (py - ay) * dy) / (dx * dx + dy * dy || 1)));
      near = Math.min(near, Math.hypot(px - ax - t * dx, py - ay - t * dy));
    }
    return inside ? Math.min(near, ...keepAway.map(f => Math.hypot(px - f.x, py - f.y))) : -near;
  };
  const xs = shape.map(p => p[0]), ys = shape.map(p => p[1]);
  let x1 = Math.min(...xs), y1 = Math.min(...ys), w = Math.max(...xs) - x1, h = Math.max(...ys) - y1;
  let best = { x: x1 + w / 2, y: y1 + h / 2, r: -Infinity };
  for (let pass = 0; pass < 3; pass++) {  // a coarse grid, then finer ones round the best spot
    for (let i = 0; i <= 16; i++) for (let j = 0; j <= 16; j++) {
      const x = x1 + w * i / 16, y = y1 + h * j / 16, r = edge(x, y);
      if (r > best.r) best = { x, y, r };
    }
    w /= 4; h /= 4; x1 = best.x - w / 2; y1 = best.y - h / 2;
  }
  return best;
}

// Where a country's name goes: inside the land shape with the most farms (the biggest if none), as far from the coast as possible.
function labelSpot(rings, own) {
  const shapes = rings.map(ring => ring.map(([x, y]) => [x, -y]));
  const score = shape => {
    const xs = shape.map(p => p[0]), ys = shape.map(p => p[1]);
    const x1 = Math.min(...xs), x2 = Math.max(...xs), y1 = Math.min(...ys), y2 = Math.max(...ys);
    return [own.filter(f => f.x >= x1 && f.x <= x2 && f.y >= y1 && f.y <= y2).length, (x2 - x1) * (y2 - y1)];
  };
  const scored = shapes.map(shape => ({ shape, score: score(shape) })).sort((a, b) => b.score[0] - a.score[0] || b.score[1] - a.score[1]);
  return pole(scored[0].shape, own);  // clear of the pins too, so the name does not sit on them
}

const clamp = (value, least, most) => Math.max(least, Math.min(most, value));

// How much of the map a docked panel hides, at the right or at the bottom. A floating card does not count.
function covered(box) {
  if (panel.hidden) return { right: 0, bottom: 0 };
  if (route && design === "card" && !COARSE) return { right: panel.offsetWidth + 8, bottom: 0 };   // docked while tracing, see place
  const p = panel.getBoundingClientRect();
  if (p.width >= box.width * 0.9) return { right: 0, bottom: box.bottom - p.top };
  if (p.height >= box.height * 0.9) return { right: box.right - p.left, bottom: 0 };
  return { right: 0, bottom: 0 };
}

// The view that shows a box of map points, with a margin, in the part of the map that is not covered.
function fit(xs, ys, margin, least) {
  const box = svg.getBoundingClientRect(), hidden = covered(box);
  const free = { w: box.width - hidden.right, h: box.height - hidden.bottom };
  const w = Math.max(least, (Math.max(...xs) - Math.min(...xs)) * margin, (Math.max(...ys) - Math.min(...ys)) * margin * free.w / free.h);
  const unit = w / free.w;
  return { x: (Math.max(...xs) + Math.min(...xs)) / 2 - w / 2, y: (Math.max(...ys) + Math.min(...ys)) / 2 - unit * free.h / 2, w: unit * box.width };
}

// Fit again after the panel opened, closed or moved.
function refit() {
  if (!shown) return;
  stop();
  glide(shown());
}

function glide(to, done, slower = 1) {
  const box = svg.getBoundingClientRect(), aspect = box.width / box.height;
  const from = { ...view };
  // Longer for a bigger change of scale: about 1.2 s nearby, up to 2.4 s from the whole world.
  const time = slower * Math.min(2400, 1200 + 350 * Math.abs(Math.log2(to.w / from.w)));
  let start = null;
  const step = now => {
    start ??= now;
    const t = Math.min(1, (now - start) / time);
    const eased = t * t * t * (t * (6 * t - 15) + 10);  // eases gently out of rest and back into it
    const w = from.w * (to.w / from.w) ** eased;
    // The centre moves in step with the width, so the target does not swing past the screen.
    const s = Math.abs(to.w - from.w) > 0.01 ? (w - from.w) / (to.w - from.w) : eased;
    const cx = from.x + from.w / 2 + (to.x + to.w / 2 - from.x - from.w / 2) * s;
    const cy = from.y + from.w / aspect / 2 + (to.y + to.w / aspect / 2 - from.y - from.w / aspect / 2) * s;
    view = { x: cx - w / 2, y: cy - w / aspect / 2, w };
    if (focus) focus.t = eased;
    const flying = flyRoute(now);
    draw();
    if (t < 1 || flying) frame = requestAnimationFrame(step);
    else done?.();
  };
  frame = requestAnimationFrame(step);
}

// Farms whose pins nearly touch (within `reach`) make one sub-region.
function subRegions(own, reach) {
  let groups = [];
  for (const farm of own) {
    const near = groups.filter(g => g.some(f => Math.hypot(f.x - farm.x, f.y - farm.y) < reach));
    groups = [...groups.filter(g => !near.includes(g)), [farm, ...near.flat()]];
  }
  return groups;
}

const ringsOf = country => Object.entries(world).filter(([name]) => countryName(name) === country).flatMap(([, r]) => r);

// The crowded spots of a country that are worth zooming into, seen from the view of the whole country.
function regionsIn(country, whole) {
  const unit = whole.w / svg.getBoundingClientRect().width;
  return subRegions(farmsIn(country), 24 * unit).filter(group => group.length > 1).map(group => {
    const xs = group.map(f => f.x), ys = group.map(f => f.y);
    const region = {
      country, count: group.length,
      cx: (Math.max(...xs) + Math.min(...xs)) / 2, cy: (Math.max(...ys) + Math.min(...ys)) / 2,
      // 0.71 of the box (not half) so the loop goes round the corner pins too.
      rx: (Math.max(...xs) - Math.min(...xs)) * 0.71 + 18 * unit, ry: (Math.max(...ys) - Math.min(...ys)) * 0.71 + 18 * unit,
      area: group.find(f => f.area)?.area,
    };
    region.name = region.area ? region.area.replace(/\b\w/g, c => c.toUpperCase()) : group[0].region || country;
    // The whole loop in view (it reaches about 1.15 times its radius), with room round it.
    region.fit = () => fit([region.cx - region.rx * 1.15, region.cx + region.rx * 1.15], [region.cy - region.ry * 1.15, region.cy + region.ry * 1.15], 1.3, mode === "shops" ? 0.1 : 2);
    region.view = region.fit();
    region.d = looseLoop(region);
    region.d2 = looseLoop(region, 1);
    return region;
  }).filter(region => region.view.w < whole.w * 0.7);  // only where zooming further helps
}

function zoomCountry(country, event) {
  stop();
  clearRoute();
  const own = farmsIn(country);
  // Mainland and the islands with farms; far islands such as the Galapagos would shrink everything.
  const rings = ringsOf(country);
  const bounds = ring => ({ x1: Math.min(...ring.map(p => p[0])), x2: Math.max(...ring.map(p => p[0])), y1: Math.min(...ring.map(p => -p[1])), y2: Math.max(...ring.map(p => -p[1])), size: ring.length });
  const all = rings.map(bounds);
  const largest = Math.max(...all.map(b => b.size));
  const seen = all.filter(b => b.size === largest || own.some(f => f.x >= b.x1 && f.x <= b.x2 && f.y >= b.y1 && f.y <= b.y2));
  shown = () => fit([...seen.flatMap(b => [b.x1, b.x2]), ...own.map(f => f.x)], [...seen.flatMap(b => [b.y1, b.y2]), ...own.map(f => f.y)], 1.15, mode === "shops" ? 0.6 : 3);
  const whole = shown();
  const box = svg.getBoundingClientRect(), unit = whole.w / box.width;
  const found = regionsIn(country, whole);
  setRegions([]);
  markCountry(country);
  const spot = labelSpot(rings, own);
  const name = country.toUpperCase();
  const size = clamp(2 * spot.r / unit * 1.3 / (name.length * 0.7), 14, 30);
  const centre = { x: whole.x + whole.w / 2, y: whole.y + whole.w * box.height / box.width / 2 };
  focusLabel(name, event ? mapPoint(event) : centre, spot, size);
  glide(whole, () => setRegions(found));
}

function zoomRegion(region, event) {
  stop();
  markCountry(null);  // the country's tint goes; the sub-region's comes
  markRegion(region);
  runRound([["path", { d: region.d }]]);
  const name = region.name.toUpperCase();
  const box = svg.getBoundingClientRect();
  const size = clamp(2 * region.rx / (region.view.w / box.width) * 0.5 / (name.length * 0.7), 12, 26);
  focusLabel(name, event ? mapPoint(event) : { x: region.cx, y: region.cy }, { x: region.cx, y: region.cy - region.ry * 0.72 }, size);
  shown = region.fit;
  region.view = region.fit();
  glide(region.view);
}

function zoom(factor, atX = 0.5, atY = 0.5) {
  const w = Math.min(360, Math.max(mode === "shops" || route ? 0.1 : 1.5, view.w * factor));
  const h = view.h * w / view.w;
  view = { x: view.x + (view.w - w) * atX, y: view.y + (view.h - h) * atY, w, h };
  keepOnMap();
  draw();
}

// The middle of the screen never leaves the world, however hard the map is thrown.
function keepOnMap() {
  view.x = clamp(view.x + view.w / 2, -180, 180) - view.w / 2;
  view.y = clamp(view.y + view.h / 2, -85, 85) - view.h / 2;
}

// Movement has weight, with a finger, a mouse or a wheel: let go and the map carries on, then slows down.
const STILL = matchMedia("(prefers-reduced-motion: reduce)");
const PAN_SLOWS = 325, ZOOM_SLOWS = 180, WHEEL_SLOWS = 70;  // ms for the speed to drop to about a third
let drag = null, moved = false, coasting = false;
let trail = [];             // the last 100 ms of the hand: { time, x, y, z }, z is the log of the map's width
const fingers = new Map();  // touches on the map, for pinch zoom

function follow(time, x, y) {
  trail.push({ time, x, y, z: Math.log(view.w) });
  while (trail[0].time < time - 100) trail.shift();
}

// Let go: carry on at the speed of the last moments, unless the hand had already stopped.
function release(time, gain) {
  const first = trail[0], last = trail.at(-1);
  trail = [];
  if (STILL.matches || !first || last.time - first.time < 10 || time - last.time > 80) return;
  const span = last.time - first.time;
  coast((last.x - first.x) / span * gain, (last.y - first.y) / span * gain, clamp((last.z - first.z) / span, -0.004, 0.004), last);
}

// Speeds are in screen pixels per ms, and for the zoom in log width per ms, around the point `at`.
function coast(vx, vy, vz, at) {
  const box = svg.getBoundingClientRect();
  const atX = (at.x - box.left) / box.width, atY = (at.y - box.top) / box.height;
  let last = null;
  cancelAnimationFrame(frame);
  coasting = true;
  const step = now => {
    const time = last === null ? 16 : Math.min(48, now - last);
    last = now;
    const unit = view.w / box.width;
    view.x -= vx * time * unit;
    view.y -= vy * time * unit;
    zoom(Math.exp(vz * time), atX, atY);
    vx *= Math.exp(-time / PAN_SLOWS);
    vy *= Math.exp(-time / PAN_SLOWS);
    vz *= Math.exp(-time / ZOOM_SLOWS);
    coasting = Math.hypot(vx, vy) > 0.02 || Math.abs(vz) > 0.0001;
    if (coasting) frame = requestAnimationFrame(step);
  };
  frame = requestAnimationFrame(step);
}

// The distance between two fingers and the point halfway between them.
function pinch() {
  const [a, b] = [...fingers.values()];
  return { far: Math.hypot(a.x - b.x, a.y - b.y), x: (a.x + b.x) / 2, y: (a.y + b.y) / 2 };
}

// The wheel adds to `zoomLeft`, and each frame uses up part of it, so notches melt into one movement.
let zoomLeft = 0, zoomAt = [0.5, 0.5];
svg.addEventListener("wheel", event => {
  event.preventDefault();
  if (!zoomLeft) stop();
  shown = null;
  const box = svg.getBoundingClientRect();
  zoomAt = [(event.clientX - box.left) / box.width, (event.clientY - box.top) / box.height];
  const lines = event.deltaMode === 1 ? 16 : 1;
  const amount = event.deltaY * lines * (event.ctrlKey ? 0.01 : 0.002);  // ctrlKey: a trackpad pinch, which sends small steps
  if (STILL.matches) { zoom(Math.exp(amount), ...zoomAt); return; }
  const idle = !zoomLeft;
  zoomLeft = clamp(zoomLeft + amount, -2.5, 2.5);
  if (!idle || !zoomLeft) return;
  let last = null;
  const step = now => {
    const time = last === null ? 16 : Math.min(48, now - last);
    last = now;
    const part = zoomLeft * (1 - Math.exp(-time / WHEEL_SLOWS));
    zoomLeft = Math.abs(zoomLeft - part) < 0.001 ? 0 : zoomLeft - part;
    zoom(Math.exp(part), ...zoomAt);
    if (zoomLeft) frame = requestAnimationFrame(step);
  };
  frame = requestAnimationFrame(step);
}, { passive: false });

svg.addEventListener("pointerdown", event => {
  tip.hidden = true;
  cancelAnimationFrame(frame);
  landRoute();
  clearTimeout(timer);
  zoomLeft = 0;
  trail = [];
  moved = coasting;  // a press that catches the moving map is not a click
  coasting = false;
  drag = { x: event.clientX, y: event.clientY, view: { ...view } };
  if (event.pointerType !== "touch") return;
  fingers.set(event.pointerId, { x: event.clientX, y: event.clientY });
  if (fingers.size > 1) { drag = null; moved = true; }  // a pinch is not a click
});
for (const type of ["pointerup", "pointercancel"]) window.addEventListener(type, event => {
  if (fingers.size === 2 && fingers.delete(event.pointerId)) {
    release(event.timeStamp, 1);
    const [left] = fingers.values();
    drag = { ...left, view: null };  // the finger still down can go on dragging
    return;
  }
  fingers.delete(event.pointerId);
  if (drag?.view && moved) release(event.timeStamp, event.pointerType === "touch" ? TOUCH_GAIN : 1);
  drag = null;
});
// A click on nothing in particular puts everything back to normal.
svg.addEventListener("click", event => {
  if (moved || event.target.closest(".origin, .ring, .pin")) return;
  if (active && insideRegion(active, mapPoint(event))) return;
  clearAll();
});
window.addEventListener("pointermove", event => {
  if (fingers.size === 2 && fingers.has(event.pointerId)) {
    const before = pinch();
    fingers.set(event.pointerId, { x: event.clientX, y: event.clientY });
    const now = pinch(), box = svg.getBoundingClientRect(), unit = view.w / box.width;
    shown = null;
    view.x -= (now.x - before.x) * unit;
    view.y -= (now.y - before.y) * unit;
    zoom((before.far / now.far) ** TOUCH_GAIN, (now.x - box.left) / box.width, (now.y - box.top) / box.height);
    follow(event.timeStamp, now.x, now.y);
    return;
  }
  if (!drag) return;
  if (!drag.view) {  // the last finger of a pinch: ignore it until it clearly moves
    if (Math.hypot(event.clientX - drag.x, event.clientY - drag.y) < 10) return;
    cancelAnimationFrame(frame);
    coasting = false;
    drag = { x: event.clientX, y: event.clientY, view: { ...view } };
  }
  const dx = event.clientX - drag.x, dy = event.clientY - drag.y;
  if (!moved && Math.hypot(dx, dy) < 4) return;
  moved = true;
  shown = null;
  const unit = view.w / svg.getBoundingClientRect().width * (event.pointerType === "touch" ? TOUCH_GAIN : 1);
  view.x = drag.view.x - dx * unit;
  view.y = drag.view.y - dy * unit;
  keepOnMap();
  draw();
  follow(event.timeStamp, event.clientX, event.clientY);
});

// ---- Tracing: arrows from the farms to the shops, whichever end was asked about ----

// Every coffee we know of, as one step list: a farm (or only a country), then the shops it passes through, in order.
let steps = null;   // worked out once per render
function chain() {
  if (steps) return steps;
  const list = [];
  for (const b of allBeans) {
    const seller = shops.find(s => s.name === b.roaster);
    const farm = farmOf(b);
    const countries = farm ? [farm.country] : b.label?.origins || [];
    if (seller && countries.length) list.push({ id: b.id, farm: farm?.key, countries, shops: [seller] });
  }
  for (const s of shops) for (const c of s.coffees || []) {
    const roaster = c.roaster && shops.find(r => r.name === c.roaster);
    list.push({ id: coffeeId(s, c), farm: c.farm && farmKey(c.farm, c.country), countries: [c.country], shops: roaster ? [roaster, s] : [s] });
  }
  return steps = list;
}

// What a farm, a shop or one coffee has to do with. A lot also goes on to the shops that serve it from the same roaster.
function linksOf(kind, id) {
  const all = chain();
  if (kind === "farms") return all.filter(l => l.farm === id);
  if (kind === "shops") return all.filter(l => l.shops.some(s => "shop|" + s.name === id));
  const one = all.find(l => l.id === id);
  return one ? all.filter(l => l === one || (one.farm && l.farm === one.farm && l.shops.length > 1 && l.shops[0] === one.shops[0])) : [];
}

let route = null;   // { kind, id, links, nodes, arrows, unit, landed }: what is traced now
const RECOIL = 280, FLIGHT = 1500, HEAD = 15;   // ms a pin draws back before it shoots; ms for one arrow; px left free for the pin at its end
const STREAK = 0.22;                            // how much of the way the bright streak behind a flying arrow covers
const traceButton = (kind, id, label) => linksOf(kind, id).length
  ? `<button type="button" class="farm-trace" data-trace="${escapeHtml(kind)}" data-id="${escapeHtml(id)}" aria-pressed="${route?.kind === kind && route.id === id}"${label ? "" : ' title="Trace" aria-label="Trace this coffee"'}>${toolIcon(TRACE_ICON)}${label ? "Trace" : ""}</button>` : "";

// A curve that bulges upwards, as { a, c, b }: start, bend, end.
function arc(a, b) {
  const dx = b.x - a.x, dy = b.y - a.y, side = dx < 0 ? -0.2 : 0.2;
  return { a, b, c: { x: (a.x + b.x) / 2 + side * dy, y: Math.max(-75, (a.y + b.y) / 2 - side * dx) } };
}
const mix = (p, q, t) => ({ x: p.x + (q.x - p.x) * t, y: p.y + (q.y - p.y) * t });
const along = ({ a, b, c }, t) => mix(mix(a, c, t), mix(c, b, t), t);

// The part of the map, in pixels, where an arrow is in plain sight: not under the panel or the buttons.
function clearing() {
  const box = svg.getBoundingClientRect(), hidden = covered(box), side = COARSE ? 28 : 60;
  return { box, left: side, top: 72, right: box.width - hidden.right - side, bottom: box.height - hidden.bottom - 40 };
}

// The view that shows every traced arrow and pin.
function fitRoute() {
  const { box, left, top, right, bottom } = clearing();
  const points = [...route.nodes, ...route.arrows.flatMap(arrow => Array.from({ length: 21 }, (_, i) => along(arrow.curve, i / 20)))];
  const xs = points.map(p => p.x), ys = points.map(p => p.y);
  const x1 = Math.min(...xs), x2 = Math.max(...xs), y1 = Math.min(...ys), y2 = Math.max(...ys);
  const unit = Math.max((x2 - x1) / (right - left), (y2 - y1) / (bottom - top), 0.4 / box.width);
  return { x: (x1 + x2) / 2 - (left + right) / 2 * unit, y: (y1 + y2) / 2 - (top + bottom) / 2 * unit, w: unit * box.width };
}

// Pins and arrows for a zoom level (`unit`: degrees per pixel). Shops too close to tell apart share one pin.
function layRoute(unit) {
  const nodes = new Map(), arrows = new Map(), groups = [];
  const allFarms = collect();
  const origin = (key, make) => { if (!nodes.has(key)) nodes.set(key, make()); return nodes.get(key); };
  const group = shop => {
    let g = groups.find(g => g.items.includes(shop)) || groups.find(g => g.items[0].country === shop.country && Math.hypot(g.x - shop.x, g.y - shop.y) < 26 * unit);
    if (!g) { g = { key: "to" + groups.length, kind: "shops", x: shop.x, y: shop.y, items: [] }; groups.push(g); nodes.set(g.key, g); }
    if (!g.items.includes(shop)) g.items.push(shop);
    return g;
  };
  const connect = (from, to, before) => {
    const key = from.key + ">" + to.key;
    if (!arrows.has(key)) arrows.set(key, { from, to, before: new Set(), t: 0, start: null, curve: arc(from, to) });
    if (before) arrows.get(key).before.add(before);
    return arrows.get(key);
  };
  const pinOf = shop => shopPins().find(s => s.name === shop.name);
  const shopPin = new Map(shops.map(s => [s, pinOf(s)]));
  if (route.kind === "shops") group(shopPin.get(shops.find(s => "shop|" + s.name === route.id)));   // the traced shop keeps its own spot
  const farmed = new Set(route.links.filter(l => l.farm).flatMap(l => l.countries));
  for (const link of route.links) {
    const farm = link.farm && allFarms.find(f => f.key === link.farm);
    // No farm named: the country stands in, unless a farm of that country is already shown.
    const starts = farm ? [origin(farm.key, () => ({ key: farm.key, kind: "farms", x: farm.x, y: farm.y, items: [farm] }))]
      : link.countries.filter(c => PLACES[plain(c)] && (!farmed.has(c) || route.kind === "coffee")).map(c =>
        origin("from" + c, () => ({ key: "from" + c, kind: "country", name: c, x: PLACES[plain(c)][0], y: -PLACES[plain(c)][1], items: [] })));
    const stops = link.shops.map(s => group(shopPin.get(s)));
    for (const from of starts) {
      let last = from, before = null;
      for (const stop of stops) if (stop !== last) { before = connect(last, stop, before); last = stop; }
    }
  }
  Object.assign(route, { nodes: [...nodes.values()], arrows: [...arrows.values()], unit });
  layers.routes.replaceChildren();
  layers.ends.replaceChildren();
  route.arrows.forEach((arrow, i) => {
    arrow.wait = i * Math.min(70, 900 / route.arrows.length);   // they take off one after another
    const g = make("g", { class: "route" + (arrow.from.kind === "country" ? " loose" : ""), style: "display: none" }, layers.routes);
    arrow.parts = [make("path", { class: "route-rim" }, g), make("path", { class: "route-line" }, g)];
    arrow.streak = make("path", { class: "route-streak" }, g);
    arrow.head = make("path", { class: "route-head", d: "M-11 -6.5L3 0L-11 6.5L-7.5 0Z" }, g);
  });
  route.nodes.forEach((node, i) => {
    const one = node.items.length === 1 ? node.items[0] : null;
    node.name = one?.name || node.name || `${node.items[0].region}, ${node.items.length} shops`;
    node.el = make("g", { class: "pin end", id: "end-" + i, tabindex: 0, role: "button", "aria-label": node.name, style: "display: none" }, layers.ends);
    make("circle", { r: COARSE ? 16 : 11, class: "hit" }, node.el);
    const body = make("g", { class: "body" }, node.el);
    if (node.kind === "country") make("circle", { r: 5, class: "route-dot" }, body);
    else drawPin(body, node.kind, [], node.el.id, one);
    node.el.onclick = () => { if (!moved) openEnd(node); };
    node.el.onkeydown = event => { if (event.key === "Enter") openEnd(node); };
  });
}

// A click on a traced pin opens it; on several shops in one spot it zooms in until they come apart.
function openEnd(node) {
  if (node.kind === "country") return;
  if (node.items.length === 1) {
    const { key } = node.items[0], go = () => press(farms.find(f => f.key === key), mode !== node.kind);
    if (mode === node.kind) go(); else setMode(node.kind).then(go);
    return;
  }
  stop();
  const items = node.items;
  shown = () => fit(items.map(s => s.x), items.map(s => s.y), 1.6, 0.1);
  glide(shown());
}

function showRoute(kind, id) {
  stop();
  clearAll();
  setRegions([]);
  route = { kind, id, links: linksOf(kind, id), nodes: [], arrows: [], landed: false };
  layRoute(0);
  // Which shops share a pin depends on the final zoom, and the final zoom on the pins.
  layRoute(fitRoute().w / svg.getBoundingClientRect().width);
  stage.classList.add("tracing");
  renderPanel();
  shown = fitRoute;
  glide(shown(), null, 1.5);   // also with Reduce Motion on: the flight is what was asked for
}

function clearRoute() {
  if (!route) return;
  route = null;
  layers.routes.replaceChildren();
  layers.ends.replaceChildren();
  stage.classList.remove("tracing");
  renderPanel();
}

// The hand takes over the map, or the panel moved: whatever is still flying lands at once.
function landRoute() {
  if (!route || route.landed) return;
  for (const arrow of route.arrows) arrow.t = 1;
  route.landed = true;
}

// The pin draws back, then kicks as its arrow leaves.
function recoil(node) {
  node.el.querySelector(".body").animate({ scale: [1, 0.72, 1.35, 1], offset: [0, 0.55, 0.75, 1], easing: "ease-out" }, RECOIL * 1.8);
}

// An arrow hits its pin: the pin bounces and a ring spreads from it.
function strike(node) {
  node.el.querySelector(".body").animate({ scale: [1, 1.4, 0.92, 1], easing: "ease-out" }, 420);
  const ring = make("circle", { r: 9, class: "route-ring" }, node.el);
  ring.animate({ scale: [1, 3.2], opacity: [0.9, 0] }, { duration: 750, easing: "ease-out" }).onfinish = () => ring.remove();
}

// Moves the arrows on by one frame; true while any is in the air. An arrow takes off once its start is in sight, and its
// head waits at the edge of the screen while the map is still zooming out, so the whole of it is always in view.
function flyRoute(now) {
  if (!route || route.landed) return false;
  const area = clearing(), unit = view.w / area.box.width;
  const top = view.y, seen = p => {
    const x = (p.x - view.x) / unit, y = (p.y - top) / unit;
    return x >= area.left - 1 && x <= area.right + 1 && y >= area.top - 1 && y <= area.bottom + 1;
  };
  for (const arrow of route.arrows) {
    if (arrow.t === 1) continue;
    if (arrow.start === null) {
      if ([...arrow.before].some(a => a.t < 1) || !seen(arrow.from)) continue;
      arrow.start = now + arrow.wait + RECOIL;
    }
    if (!arrow.drawn && now >= arrow.start - RECOIL) { arrow.drawn = true; recoil(arrow.from); }
    const p = clamp((now - arrow.start) / FLIGHT, 0, 1), eased = 1 - (1 - p) ** 2.6;   // leaves fast, arrives gently
    while (arrow.t < eased) {
      const next = Math.min(eased, arrow.t + 0.005);
      if (!seen(along(arrow.curve, next))) break;
      arrow.t = next;
    }
    if (arrow.t === 1) strike(arrow.to);
  }
  route.landed = route.arrows.every(a => a.t === 1);
  return !route.landed;
}

// Puts the traced arrows and pins where the current view wants them; `label` writes a name beside a pin.
function drawRoute(unit, label) {
  if (route.landed && Math.abs(Math.log(unit / route.unit)) > 0.3) {   // zoomed since: shops may come apart, or join
    layRoute(unit);
    for (const arrow of route.arrows) arrow.t = 1;
  }
  for (const { curve, t, parts, head, streak } of route.arrows) {
    const length = Math.hypot(curve.b.x - curve.a.x, curve.b.y - curve.a.y);
    const end = t * Math.max(0.3, 1 - HEAD * unit / length), tip = along(curve, end), bend = mix(curve.a, curve.c, end), back = mix(curve.c, curve.b, end);
    for (const part of parts) part.setAttribute("d", `M${curve.a.x} ${curve.a.y}Q${bend.x} ${bend.y} ${tip.x} ${tip.y}`);
    head.setAttribute("transform", `translate(${tip.x} ${tip.y}) scale(${unit * (1 + 0.7 * (1 - t))}) rotate(${Math.atan2(back.y - bend.y, back.x - bend.x) * 180 / Math.PI})`);
    const tail = Math.max(0, end - STREAK), from = along(curve, tail), turn = mix(mix(curve.a, curve.c, tail), mix(curve.c, curve.b, tail), end);
    streak.setAttribute("d", t < 1 ? `M${from.x} ${from.y}Q${turn.x} ${turn.y} ${tip.x} ${tip.y}` : "");
    head.parentNode.style.display = t > 0 ? "" : "none";
  }
  const asked = route.kind === "coffee" ? null : route.id, area = clearing();
  const main = node => node.items.some(item => item.key === asked);
  for (const node of [...route.nodes].sort((a, b) => main(b) - main(a) || (b.kind === "shops") - (a.kind === "shops"))) {
    const up = main(node) || route.arrows.some(a => (a.from === node && (a.drawn || a.t > 0)) || (a.to === node && a.t === 1));
    node.el.style.display = up ? "" : "none";
    node.el.setAttribute("transform", `translate(${node.x} ${node.y}) scale(${unit})`);
    if (!up) continue;
    // A farm's name sits beside it; a shop's goes underneath, clear of the arrows and not past the edge.
    const width = node.name.length * 6.6 * unit, edge = view.x + (area.right + (COARSE ? 24 : 54)) * unit;
    if (node.kind === "shops") label(Math.min(node.x - width / 2, edge - width), node.y + 22 * unit, node.name, main(node) ? "pin-name end picked" : "pin-name end", 11);
    else label(node.x + 17 * unit, node.y, node.name, main(node) ? "pin-name end picked" : "pin-name end", 11);
  }
}

function beanList(farm) {
  const roasters = Map.groupBy(farm.beans, b => b.roaster);
  return [...roasters].sort().map(([roaster, beans]) => `<button type="button" class="farm-roaster" data-roaster="${escapeHtml(roaster)}" aria-pressed="${traced.has(roaster)}" title="Show this roaster's farms on the map" style="--roaster: ${roasterColor(roaster)}">${escapeHtml(roaster)}</button><ul>${beans.map(b =>
    `<li><a href="${escapeHtml(b.url)}" data-lot="${escapeHtml(b.id)}" target="_blank" rel="noopener" title="Show in Browse">${escapeHtml(b.title)}</a>${b.available ? "" : " <span>sold out</span>"}${traceButton("coffee", b.id)}</li>`).join("")}</ul>`).join("");
}

// What the shops serve from this farm, and what a shop serves or sells; each entry leads to the other side.
const shopLink = name => `<button type="button" class="farm-link" data-mode="shops" data-key="${escapeHtml("shop|" + name)}">${escapeHtml(name)}</button>`;
const farmLink = (farm, name) => `<button type="button" class="farm-link" data-mode="farms" data-key="${escapeHtml(farm)}">${escapeHtml(name)}</button>`;
const menuList = farm => [...Map.groupBy(farm.menus, m => m.shop)].map(([shop, served]) =>
  `${shopLink(shop.name)}<ul>${served.map(({ coffee }) =>
    `<li>${escapeHtml(coffee.name)}${traceButton("coffee", coffeeId(shop, coffee))}<small>${escapeHtml(coffee.about)}</small></li>`).join("")}</ul>`).join("");
const titled = (title, list) => list ? `<h4 class="farm-cafes">${title}</h4>${list}` : "";
function shopLists(shop) {
  const placed = new Set(collect().map(f => f.key));
  const name = (farm, text) => farm && placed.has(farm) ? farmLink(farm, text) : escapeHtml(text);
  const menu = (shop.coffees || []).map(c =>
    `<li>${name(c.farm && farmKey(c.farm, c.country), c.name)}${traceButton("coffee", coffeeId(shop, c))}<small>${escapeHtml(`${c.country}. ${c.about}`)}</small></li>`).join("");
  const lots = allBeans.filter(b => b.roaster === shop.name && b.available).map(b =>
    `<li>${name(farmOf(b)?.key, b.title)}${traceButton("coffee", b.id)}<small>${escapeHtml((b.label?.origins || []).join(", "))}</small></li>`).join("");
  const roasters = [...new Set((shop.coffees || []).map(c => c.roaster).filter(Boolean))];
  const served = shops.filter(s => (s.coffees || []).some(c => c.roaster === shop.name));
  return titled("Roasted by", roasters.map(shopLink).join("<br>")) + titled("Roasts for", served.map(s => shopLink(s.name)).join("<br>"))
    + titled("Menu", menu && `<ul>${menu}</ul>`) + titled("Beans for sale", lots && `<ul>${lots}</ul>`);
}

function linkPins() {
  panel.querySelectorAll(".farm-link").forEach(link => {
    link.onclick = event => {
      event.stopPropagation();
      setMode(link.dataset.mode).then(() => press(farms.find(f => f.key === link.dataset.key), true));
    };
  });
  panel.querySelectorAll(".farm-trace").forEach(button => {
    button.onclick = event => {
      event.stopPropagation();
      if (button.getAttribute("aria-pressed") === "true") { stop(); clearRoute(); draw(); return; }
      picked ||= hovered;
      showRoute(button.dataset.trace, button.dataset.id);
    };
  });
}

function trace(name) {
  if (name === null) traced.clear();
  else traced.has(name) ? traced.delete(name) : traced.add(name);
  const farm = farms.find(f => f.key === picked);
  if (farm && !visible(farm)) picked = null;
  renderRoasters();
  paintPins();
  if (chosen && !active) setRegions(regionsIn(chosen, view));
  renderPanel();
  draw();
}

function renderRoasters() {
  const list = roasterMenu.querySelector(".farm-roaster-list");
  list.replaceChildren();
  for (const name of roasterNames()) {
    const count = farms.filter(f => f.beans.some(b => b.roaster === name)).length;
    const button = document.createElement("button");
    button.type = "button";
    button.className = "farm-roaster";
    button.setAttribute("aria-pressed", traced.has(name));
    button.style.setProperty("--roaster", roasterColor(name));
    button.innerHTML = `${escapeHtml(name)} <span>${count}</span>`;
    button.onclick = () => trace(name);
    list.append(button);
  }
  if (traced.size) {
    const clear = document.createElement("button");
    clear.type = "button";
    clear.className = "farm-clear";
    clear.textContent = "Clear";
    clear.onclick = () => trace(null);
    list.append(clear);
  }
  roasterMenu.querySelector("summary").textContent = traced.size ? `Roasters (${traced.size})` : "Roasters";
}

function renderPanel() {
  const farm = farms.find(f => f.key === (picked || hovered));
  panel.hidden = !farm;
  if (!farm) return;
  const where = [...new Set([farm.region, farm.country])].filter(Boolean).join(", ");
  const scrolled = panel.dataset.key === farm.key ? panel.querySelector(".farm-beans")?.scrollTop : 0;   // tracing redraws the same panel
  panel.dataset.key = farm.key;
  if (mode === "shops") {
    const roles = [farm.roasts && `Roasts${farm.roasts_as ? ` as ${farm.roasts_as}` : ""}`, farm.serves && (farm.roasts ? "serves" : "Serves")].filter(Boolean).join(", ");
    const lists = shopLists(farm);
    const search = encodeURIComponent([farm.name, farm.address, where].filter(Boolean).join(", "));
    panel.innerHTML = `<button class="farm-close" type="button" aria-label="Close">&times;</button>
      <header><h3>${escapeHtml(farm.name)}</h3><div class="farm-where">${escapeHtml(where)}</div>${roles ? `<div class="farm-roles">${escapeHtml(roles)}</div>` : ""}${traceButton("shops", farm.key, true)}</header>
      <div class="farm-about">${farm.note ? `<p class="farm-history">${escapeHtml(farm.note)}</p>` : ""}
        <p class="farm-address">${escapeHtml(farm.address || "Address not known, the pin is in the middle of the city")}</p>
        ${farm.address ? `<a class="farm-maps" href="${escapeHtml(/google|goo\.gl/.test(farm.link || "") ? farm.link : "https://www.google.com/maps/search/?api=1&query=" + search)}" target="_blank" rel="noopener">Open in Google Maps</a>` : ""}
        ${farm.link && !/google|goo\.gl/.test(farm.link) ? `<a class="farm-maps" href="${escapeHtml(farm.link)}" target="_blank" rel="noopener">Website</a>` : ""}</div>
      ${lists ? `<div class="farm-beans">${lists}</div>` : ""}`;
    linkPins();
    if (lists) panel.querySelector(".farm-beans").scrollTop = scrolled;
    panel.querySelector(".farm-close").onclick = () => { pick(null); refit(); };
    return;
  }
  panel.innerHTML = `<button class="farm-close" type="button" aria-label="Close">&times;</button>
    <header><h3>${escapeHtml(farm.name)}</h3><div class="farm-where">${escapeHtml(where)}</div>
      ${farm.producers.size ? `<div class="farm-where">${escapeHtml([...farm.producers].join(", "))}</div>` : ""}${traceButton("farms", farm.key, true)}</header>
    <div class="farm-about">
      <p class="farm-history">${escapeHtml(farm.history || "No history in the listings yet.")}</p>
      <div class="farm-profile"><div><b>What it is about</b><span>Coming soon</span></div><div><b>Great if looking for</b><span>Coming soon</span></div></div>
    </div>
    <div class="farm-beans">${beanList(farm)}${titled("On the menu", menuList(farm))}</div>`;
  linkPins();
  panel.querySelector(".farm-beans").scrollTop = scrolled;
  panel.querySelector(".farm-close").onclick = () => { pick(null); refit(); };
  // The app opens the lot in Browse; the shop link stays for lots it does not list.
  panel.querySelectorAll("[data-lot]").forEach(link => { link.onclick = event => { if (window.openLot?.(link.dataset.lot)) event.preventDefault(); }; });
  panel.querySelectorAll(".farm-roaster").forEach(button => { button.onclick = event => { event.stopPropagation(); picked ||= farm.key; trace(button.dataset.roaster); }; });
}
// A previewed card stays while the pointer is on it, and is pinned by clicking it.
panel.onpointerenter = () => clearTimeout(leaveTimer);
panel.onpointerleave = () => unhover();
panel.addEventListener("click", event => { if (!picked && hovered && !event.target.closest("button, a")) pick(hovered); });

// The floating card sits beside its pin; the other designs are placed by CSS.
function place() {
  panel.style.left = panel.style.top = "";
  const farm = farms.find(f => f.key === (picked || hovered));
  if (design !== "card" || COARSE || !farm) return;
  const box = svg.getBoundingClientRect(), unit = view.w / box.width;
  if (route) {   // out of the arrows' way
    panel.style.left = `${box.width - panel.offsetWidth - 8}px`;
    panel.style.top = "8px";
    return;
  }
  const x = (farm.x - view.x) / unit, y = (farm.y - view.y) / unit;
  const left = x + 18 + panel.offsetWidth > box.width ? x - 18 - panel.offsetWidth : x + 18;
  panel.style.left = `${Math.max(8, left)}px`;
  panel.style.top = `${Math.max(8, Math.min(y - 60, box.height - panel.offsetHeight - 8))}px`;
}

function pick(key) {
  picked = key;
  hovered = null;
  tip.hidden = true;
  renderPanel();
  draw();
}

function setDesign(name) {
  design = name;
  hovered = null;
  renderPanel();
  localStorage.setItem("farmDesign", name);
  stage.dataset.design = name;
  for (const button of designBox?.children || []) button.setAttribute("aria-pressed", button.dataset.design === name);
  draw();
}

// In Settings; the phone has no such choice.
const designBox = document.getElementById("farmDesign");
if (designBox) {
  designBox.innerHTML = DESIGNS.map(([key, name, icon]) => `<button type="button" data-design="${key}" title="${name}" aria-label="${name}" aria-pressed="${key === design}">${toolIcon(icon)}</button>`).join("");
  designBox.onclick = event => {
    const button = event.target.closest("button");
    if (button) setDesign(button.dataset.design);
  };
}

const lookMenu = document.getElementById("farmLook");
lookMenu.querySelector(".farm-looks").innerHTML = LOOKS.map(([key, name]) => `<button type="button" data-look="${key}">${thumb(key)}${name}</button>`).join("");
lookMenu.querySelector(".farm-looks").onclick = event => {
  const button = event.target.closest("button");
  if (button) setLook(button.dataset.look);
};
function setLook(name) {
  look = name;
  localStorage.setItem("farmLook", name);
  stage.dataset.look = name;
  lookMenu.querySelector("summary").innerHTML = thumb(name);
  for (const button of lookMenu.querySelectorAll("button")) button.setAttribute("aria-pressed", button.dataset.look === name);
}
setLook(look);

const worldButton = document.getElementById("farmReset");
worldButton.innerHTML = toolIcon(WORLD_ICON);
worldButton.onclick = () => {
  stop();
  clearAll();
  setRegions([]);
  goHome();
};

// The whole coffee belt, or everywhere there is a shop.
function goHome() {
  shown = mode === "shops" ? () => fit(farms.map(f => f.x), farms.map(f => f.y), 1.8, 8)
    : () => fit([WORLD_VIEW.x, WORLD_VIEW.x + WORLD_VIEW.w], [-4], 1, WORLD_VIEW.w);
  glide(shown());
}

const modeButtons = document.querySelectorAll("#farmMode button");
for (const button of modeButtons) drawPin(make("svg", { viewBox: "-14 -14 28 28" }, button), button.dataset.mode, [], "");
function showMode() {
  for (const button of modeButtons) button.setAttribute("aria-pressed", button.dataset.mode === mode);
  roasterMenu.hidden = mode === "shops";  // it filters farms
}
function setMode(name) {
  mode = name;
  localStorage.setItem("atlasMode", mode);
  stop();
  picked = hovered = null;
  traced.clear();
  return window.renderFarms();
}
for (const button of modeButtons) button.onclick = () => {
  if (mode !== button.dataset.mode) setMode(button.dataset.mode).then(goHome);
};
new ResizeObserver(draw).observe(stage);

// On a touch screen, a tap on the map while a menu is open only closes the menu.
document.addEventListener("click", event => {
  const open = document.querySelector(".farm-menu[open]");
  if (!open || open.contains(event.target)) return;
  open.open = false;
  if (!COARSE || !svg.contains(event.target)) return;
  event.stopPropagation();
  event.preventDefault();
}, true);

// The lots that have a pin, and showing one of them.
window.mappedLots = () => new Set(collect().flatMap(f => f.beans.map(b => b.id)));
window.showLot = id => { wanted = id; };  // shown at the next render

let worldLoad = null;
window.renderFarms = async () => {
  const first = !worldLoad;
  [world, shops] = await (worldLoad ||= Promise.all(["world.json", "shops.json"].map(file => fetch(file).then(response => response.json()))));
  if (wanted) mode = "farms";
  steps = null;
  farms = mode === "shops" ? shopPins() : collect();
  showMode();
  regions = [];
  build();
  renderRoasters();
  renderPanel();
  setDesign(design);
  if (first && mode === "shops") goHome();
  const farm = wanted && farms.find(f => f.beans.some(b => b.id === wanted));
  if (!farm) return;
  wanted = null;
  if (!visible(farm)) trace(null);
  press(farm);
};
})();
