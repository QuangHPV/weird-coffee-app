// The Atlas tab: a map with one pin per farm (or per cafe, from cafes.json), and a panel about the clicked one.
// Country outlines are world.json (Natural Earth, public domain). x is longitude, y is minus latitude.
// Pin places are approximate: the centre of the farm's region, or of its country.

(() => {
const PLACES = {
  bolivia: [-64.7, -16.7], "bolinda valley": [-67.6, -15.9], bolinda: [-67.6, -15.9], caranavi: [-67.57, -15.83], "la asunta": [-67.2, -16.13], yungas: [-67.4, -16.3], "la paz": [-68.1, -16.5],
  brazil: [-47.5, -15.5], "campo das vertentes": [-44.2, -21.1], "campos das vertentes": [-44.2, -21.1], "santo antonio do amparo": [-44.9, -20.9], cerrado: [-46.9, -18.9], mantiqueira: [-45.3, -22.2], "sul de minas gerais": [-45.6, -21.6], "minas gerais": [-45.0, -19.5],
  colombia: [-74.3, 4.6], antioquia: [-75.6, 6.5], aponte: [-77.0, 1.4], narino: [-77.5, 1.3], gaitania: [-75.8, 3.15], tolima: [-75.3, 4.0], garzon: [-75.63, 2.2], pitalito: [-76.05, 1.85], huila: [-75.7, 2.5], inza: [-76.06, 2.55], jambalo: [-76.32, 2.78], popayan: [-76.6, 2.44], "popayan cauca": [-76.6, 2.44], cauca: [-76.8, 2.4], quindio: [-75.7, 4.5], "valle del cauca": [-76.5, 3.9],
  "costa rica": [-84.0, 9.9], aquiares: [-83.7, 9.93], turrialba: [-83.68, 9.9], brunca: [-83.3, 9.2], naranjo: [-84.38, 10.1], "western valley": [-84.45, 10.05], "central valley": [-84.1, 9.95],
  ecuador: [-78.5, -1.5], loja: [-79.2, -4.0], "yunguilla valley": [-79.3, -3.3],
  "el salvador": [-88.9, 13.75], alegria: [-88.49, 13.5], usulutan: [-88.45, 13.35], "tecapa-chinameca": [-88.5, 13.52], "apaneca-ilamatepec": [-89.65, 13.85], chalatenango: [-88.94, 14.15], "la palma": [-89.17, 14.32], "santa ana": [-89.56, 13.98],
  ethiopia: [39.5, 8.6], arbegona: [38.7, 6.7], "bench maji": [35.5, 6.9], bensa: [38.9, 6.5], sidama: [38.5, 6.75], "east guji": [39.2, 5.9], faficho: [38.4, 6.9], gedeb: [38.25, 5.9], gedeo: [38.3, 6.1], yirgacheffe: [38.2, 6.16], guji: [38.9, 5.8], "west arsi": [39.2, 7.0], oromia: [39.0, 7.5], hambela: [38.4, 5.9], uraga: [38.6, 6.15],
  guatemala: [-90.4, 15.5], acatenango: [-90.94, 14.55], huehuetenango: [-91.47, 15.32], "concepcion huista": [-91.67, 15.62], "la libertad": [-91.87, 15.5], palencia: [-90.36, 14.67], "san jose pinula": [-90.41, 14.55], fraijanes: [-90.44, 14.46],
  honduras: [-86.6, 14.9], chinacla: [-88.0, 14.15], marcala: [-88.04, 14.16], "santa barbara": [-88.25, 14.92], lempira: [-88.6, 14.4],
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
// The panel designs: [key, name, icon]. The phone gives its own list, as all of its designs are bottom sheets.
const frameIcon = inside => `<rect x="3" y="4" width="18" height="16" rx="2"/>${inside}`;
const DESIGNS = window.farmDesigns || [["side", "Side panel", frameIcon('<path d="M14 4v16"/>')],
  ["card", "Floating card", frameIcon('<rect x="12" y="8" width="6" height="7" rx="1" fill="currentColor"/>')],
  ["sheet", "Bottom sheet", frameIcon('<path d="M3 13h18"/>')]];
const WORLD_ICON = '<circle cx="12" cy="12" r="9"/><path d="M3 12h18M12 3c3 3 3 15 0 18M12 3c-3 3-3 15 0 18"/>';
const toolIcon = icon => `<svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${icon}</svg>`;
const WORLD_VIEW = { x: -112, w: 270, y: null };  // y: set so the coffee belt sits in the middle
const COARSE = matchMedia("(pointer: coarse)").matches;  // a touch screen
const TOUCH_GAIN = 1.3;                                  // the map moves a bit further than the finger
const ROASTER_COLORS = ["#e6194b", "#2f9e44", "#4363d8", "#f58231", "#911eb4", "#00897b", "#d6279b", "#9a6324", "#6b7a00", "#c92a2a"];

const plain = text => text.normalize("NFD").replace(/\p{M}/gu, "").toLowerCase().trim();
const svgNs = "http://www.w3.org/2000/svg";
let mode = localStorage.getItem("atlasMode") === "cafes" ? "cafes" : "farms";
let cafes = [];
const count = n => `${n} ${mode === "cafes" ? "cafe" : "farm"}${n === 1 ? "" : "s"}`;
let world = null, view = { ...WORLD_VIEW }, picked = null, farms = [];
let design = localStorage.getItem("farmDesign") || "side";
let pinStyle = localStorage.getItem("farmPin") || "bean";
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

// One farm per farm name and country; the producer stands in when no farm is named.
// Farms come from the roasters' listings and from what the cafes pour (cafes.json).
function collect() {
  const found = new Map();
  for (const b of allBeans) {
    const l = b.label;
    if (!l || (l.origins || []).length !== 1) continue;
    const name = b.farm?.farm || (l.producer && !l.producer.includes(";") ? l.producer : null);
    if (!name || /smallholder|farmers|producers/i.test(name)) continue;  // a group, not a place
    const country = l.origins[0];
    const key = farmKey(name, country);
    if (!found.has(key)) found.set(key, { key, name, country, region: null, producers: new Set(), history: "", beans: [], cafes: [] });
    const farm = found.get(key);
    farm.region ||= l.region;
    if (l.producer) farm.producers.add(l.producer);
    if ((b.farm?.history || "").length > farm.history.length) farm.history = b.farm.history;
    farm.beans.push(b);
  }
  for (const cafe of cafes) for (const coffee of cafe.coffees || []) {
    if (!coffee.farm) continue;
    const key = farmKey(coffee.farm, coffee.country);
    if (!found.has(key)) found.set(key, { key, name: coffee.farm, country: coffee.country, region: coffee.region, producers: new Set(), history: "", beans: [], cafes: [] });
    found.get(key).cafes.push({ cafe, coffee });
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

// Cafes take the same shape as farms, so the map treats both alike.
function cafePins() {
  return cafes.map(cafe => ({ ...cafe, key: "cafe|" + cafe.name, region: cafe.city, area: null, producers: new Set(), history: "", beans: [], x: cafe.at[0], y: -cafe.at[1] }));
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
  chosen = active = focus = null;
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
  layers = Object.fromEntries(["land", "sketch", "regions", "names", "pop", "pins", "run"].map(name => [name, make("g", {}, svg)]));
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

// The pin shapes to choose from. "shape" is the silhouette (filled, or sliced between traced roasters);
// "extra" is drawn over it. Sizes are for a pin about 16 px tall.
const BEAN_CREASE = "M.4 -6.6C3.6 -2.6 -3.4 2.6 -.4 6.6";
const PIN_STYLES = {
  bean: { label: "Bean", spin: 40, shape: [["ellipse", { rx: 5.6, ry: 8 }]], extra: [["path", { d: BEAN_CREASE, class: "crease" }]] },
  beans: {
    label: "Beans", spin: 25,
    shape: [["ellipse", { cx: -3.6, cy: -2.6, rx: 3.5, ry: 5, transform: "rotate(-28 -3.6 -2.6)" }], ["ellipse", { cx: 3.8, cy: -2, rx: 3.5, ry: 5, transform: "rotate(24 3.8 -2)" }], ["ellipse", { cx: 0, cy: 4.8, rx: 3.5, ry: 5, transform: "rotate(4 0 4.8)" }]],
    extra: [["path", { d: "M.2 -2.6C2 -.6 -2 1.2 -.2 3", class: "crease", transform: "translate(-3.6 -2.6) rotate(-28)" }], ["path", { d: "M.2 -2.6C2 -.6 -2 1.2 -.2 3", class: "crease", transform: "translate(3.8 -2) rotate(24)" }], ["path", { d: "M.2 -2.6C2 -.6 -2 1.2 -.2 3", class: "crease", transform: "translate(0 4.8) rotate(4)" }]],
  },
  cherry: {
    label: "Cherry", spin: 10, shape: [["circle", { cx: 0, cy: 2.5, r: 6.6 }]],
    extra: [["path", { d: "M0 -4C0 -6.5 1.6 -8.5 4 -9", class: "stem" }], ["path", { d: "M2.4 -8.6C4.4 -11 8.4 -10.4 8.8 -8C6.8 -6.6 4 -6.9 2.4 -8.6Z", class: "leafg" }], ["ellipse", { cx: -2.4, cy: 0, rx: 1.4, ry: 2.2, class: "shine", transform: "rotate(20 -2.4 0)" }]],
  },
  tree: {
    label: "Tree", spin: 8, shape: [["circle", { cx: 0, cy: -2.5, r: 7 }]],
    extra: [["path", { d: "M-1.4 4H1.4V10H-1.4Z", class: "trunk" }], ["circle", { cx: -3, cy: -4.4, r: 1.5, class: "cherryred" }], ["circle", { cx: 3, cy: -1.6, r: 1.5, class: "cherryred" }], ["circle", { cx: -.4, cy: -.4, r: 1.5, class: "cherryred" }], ["circle", { cx: .6, cy: -6.2, r: 1.5, class: "cherryred" }]],
  },
  leaf: {
    label: "Leaf and beans", spin: 10,
    shape: [["path", { d: "M-1 -9.5C6.5 -5 6.5 4 -1 9.5C-8.5 4 -8.5 -5 -1 -9.5Z", transform: "rotate(-14)" }], ["ellipse", { cx: 6, cy: 3.6, rx: 2.8, ry: 3.8, transform: "rotate(28 6 3.6)" }], ["ellipse", { cx: 3.4, cy: 8, rx: 2.6, ry: 3.5, transform: "rotate(-10 3.4 8)" }]],
    extra: [["path", { d: "M-1 -7.5V9M-1 -3L2.4 -5.4M-1 .6L3.2 -2M-1 4L2.2 1.6M-1 -3L-4.4 -5.4M-1 .6L-5.2 -2M-1 4L-4.2 1.6", class: "crease thin", transform: "rotate(-14)" }]],
  },
  farm: {
    label: "Farmhouse", spin: 0, shape: [["path", { d: "M-7 8.5V-1.5L0 -8.5L7 -1.5V8.5Z" }]],
    extra: [["path", { d: "M-2.5 8.5V2.4H2.5V8.5", class: "crease" }], ["path", { d: "M-7.6 -1L0 -8.6L7.6 -1", class: "crease" }]],
  },
};

// Draws one pin shape into `parent`: a single fill, or one slice per colour (several traced roasters).
function drawPin(parent, styleName, colours, tilt, id) {
  const style = PIN_STYLES[styleName] || PIN_STYLES.bean;
  const g = make("g", { transform: `rotate(${tilt}) scale(1.3)` }, parent);
  if (colours.length > 1) {
    const clip = make("clipPath", { id: "shape-" + id }, g);
    for (const [tag, attributes] of style.shape) make(tag, attributes, clip);
    const slices = make("g", { "clip-path": `url(#shape-${id})` }, g);
    colours.forEach((colour, i) => {
      const at = k => `${14 * Math.sin(2 * Math.PI * k / colours.length)} ${-14 * Math.cos(2 * Math.PI * k / colours.length)}`;
      make("path", { d: `M0 0L${at(i)}A14 14 0 0 1 ${at(i + 1)}Z`, fill: colour }, slices);
    });
    for (const [tag, attributes] of style.shape) make(tag, { ...attributes, class: "rim", fill: "none" }, g);
  } else {
    for (const [tag, attributes] of style.shape) {
      const shape = make(tag, { ...attributes, class: "rim dot" }, g);
      if (colours.length) shape.style.fill = colours[0];
    }
  }
  for (const [tag, attributes] of style.extra) make(tag, attributes, g);
}

// A pin's shape: the usual colour, or the traced roasters' colours as slices when there are several.
function paintPins() {
  for (const f of farms) {
    const pin = pins.get(f.key);
    const body = pin.querySelector(".body");
    body.replaceChildren();
    const names = tracedAt(f);
    // Tilted a different way for each farm, so a cluster does not look stamped.
    const hash = [...f.key].reduce((sum, c) => sum + c.charCodeAt(0), 0);
    const spin = (PIN_STYLES[pinStyle] || PIN_STYLES.bean).spin;
    drawPin(body, pinStyle, names.map(roasterColor), spin ? hash % (2 * spin) - spin : 0, pin.id);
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
  const close = mode === "cafes" ? 0.4 : 5;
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
  if (view.w < 45) {  // close enough to show the growing regions
    const areas = new Map();
    for (const f of farms) if (f.area && visible(f)) areas.set(f.area, PLACES[f.area]);
    for (const [name, [x, y]] of areas) label(x - name.length * 3 * unit, -y - 16 * unit, name.toUpperCase(), "area-name", 10);
  }

  // Picked farm first, then the traced ones, so their names win the space.
  const rank = f => f.key === picked ? 2 : traced.size && tracedAt(f).length ? 1 : 0;
  for (const f of farms.filter(visible).sort((a, b) => rank(b) - rank(a))) {
    const pin = pins.get(f.key);
    pin.setAttribute("transform", `translate(${f.x} ${f.y}) scale(${unit})`);
    pin.classList.toggle("picked", f.key === picked);
    const name = mode === "cafes" && view.w > 2.5 ? f.region : f.name;  // from afar, a city's cafes share one spot
    label(f.x + (f.key === picked ? 13 : 10) * unit, f.y, name, f.key === picked ? "pin-name picked" : "pin-name", 11);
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

function glide(to, done) {
  const box = svg.getBoundingClientRect(), aspect = box.width / box.height;
  const from = { ...view };
  // Longer for a bigger change of scale: about 1.2 s nearby, up to 2.4 s from the whole world.
  const time = Math.min(2400, 1200 + 350 * Math.abs(Math.log2(to.w / from.w)));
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
    draw();
    if (t < 1) frame = requestAnimationFrame(step);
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
    region.fit = () => fit([region.cx - region.rx * 1.15, region.cx + region.rx * 1.15], [region.cy - region.ry * 1.15, region.cy + region.ry * 1.15], 1.3, mode === "cafes" ? 0.1 : 2);
    region.view = region.fit();
    region.d = looseLoop(region);
    region.d2 = looseLoop(region, 1);
    return region;
  }).filter(region => region.view.w < whole.w * 0.7);  // only where zooming further helps
}

function zoomCountry(country, event) {
  stop();
  const own = farmsIn(country);
  // Mainland and the islands with farms; far islands such as the Galapagos would shrink everything.
  const rings = ringsOf(country);
  const bounds = ring => ({ x1: Math.min(...ring.map(p => p[0])), x2: Math.max(...ring.map(p => p[0])), y1: Math.min(...ring.map(p => -p[1])), y2: Math.max(...ring.map(p => -p[1])), size: ring.length });
  const all = rings.map(bounds);
  const largest = Math.max(...all.map(b => b.size));
  const seen = all.filter(b => b.size === largest || own.some(f => f.x >= b.x1 && f.x <= b.x2 && f.y >= b.y1 && f.y <= b.y2));
  shown = () => fit([...seen.flatMap(b => [b.x1, b.x2]), ...own.map(f => f.x)], [...seen.flatMap(b => [b.y1, b.y2]), ...own.map(f => f.y)], 1.15, mode === "cafes" ? 0.6 : 3);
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
  const w = Math.min(360, Math.max(mode === "cafes" ? 0.1 : 1.5, view.w * factor));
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

function beanList(farm) {
  const roasters = Map.groupBy(farm.beans, b => b.roaster);
  return [...roasters].sort().map(([roaster, beans]) => `<button type="button" class="farm-roaster" data-roaster="${escapeHtml(roaster)}" aria-pressed="${traced.has(roaster)}" title="Show this roaster's farms on the map" style="--roaster: ${roasterColor(roaster)}">${escapeHtml(roaster)}</button><ul>${beans.map(b =>
    `<li><a href="${escapeHtml(b.url)}" data-lot="${escapeHtml(b.id)}" target="_blank" rel="noopener" title="Show in Browse">${escapeHtml(b.title)}</a>${b.available ? "" : " <span>sold out</span>"}</li>`).join("")}</ul>`).join("");
}

// What the cafes pour from this farm, and what a cafe pours; each entry leads to the other side.
const cafeList = farm => [...Map.groupBy(farm.cafes, c => c.cafe)].map(([cafe, poured]) =>
  `<button type="button" class="farm-link" data-mode="cafes" data-key="${escapeHtml("cafe|" + cafe.name)}">${escapeHtml(cafe.name)}</button><ul>${poured.map(({ coffee }) =>
    `<li>${escapeHtml(coffee.name)}<small>${escapeHtml(coffee.about)}</small></li>`).join("")}</ul>`).join("");
const coffeeList = cafe => `<ul>${(cafe.coffees || []).map(c =>
  `<li>${c.farm ? `<button type="button" class="farm-link" data-mode="farms" data-key="${escapeHtml(farmKey(c.farm, c.country))}">${escapeHtml(c.name)}</button>` : escapeHtml(c.name)}<small>${escapeHtml(`${c.country}. ${c.about}`)}</small></li>`).join("")}</ul>`;

function linkPins() {
  panel.querySelectorAll(".farm-link").forEach(link => {
    link.onclick = event => {
      event.stopPropagation();
      setMode(link.dataset.mode).then(() => press(farms.find(f => f.key === link.dataset.key), true));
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

function renderPinMenu() {
  const list = document.querySelector("#farmPins .farm-roaster-list");
  list.replaceChildren();
  for (const [name, style] of Object.entries(PIN_STYLES)) {
    const button = document.createElement("button");
    button.type = "button";
    button.className = "farm-pin";
    button.setAttribute("aria-pressed", name === pinStyle);
    drawPin(make("svg", { viewBox: "-11 -12 22 24", width: 22, height: 24 }, button), name, [], 0, "menu-" + name);
    button.append(style.label);
    button.onclick = () => {
      pinStyle = name;
      localStorage.setItem("farmPin", name);
      renderPinMenu();
      paintPins();
    };
    list.append(button);
  }
}

function renderPanel() {
  const farm = farms.find(f => f.key === (picked || hovered));
  panel.hidden = !farm;
  if (!farm) return;
  const where = [farm.region, farm.country].filter(Boolean).join(", ");
  if (mode === "cafes") {
    const search = encodeURIComponent([farm.name, farm.address, where].filter(Boolean).join(", "));
    panel.innerHTML = `<button class="farm-close" type="button" aria-label="Close">&times;</button>
      <header><h3>${escapeHtml(farm.name)}</h3><div class="farm-where">${escapeHtml(where)}</div></header>
      <div class="farm-about"><p class="farm-history">${escapeHtml(farm.note)}</p>
        ${farm.address ? `<p class="farm-address">${escapeHtml(farm.address)}</p>` : ""}
        <a class="farm-maps" href="${escapeHtml(farm.link || "https://www.google.com/maps/search/?api=1&query=" + search)}" target="_blank" rel="noopener">Open in Google Maps</a></div>
      ${farm.coffees ? `<div class="farm-beans">${coffeeList(farm)}</div>` : ""}`;
    linkPins();
    panel.querySelector(".farm-close").onclick = () => { pick(null); refit(); };
    return;
  }
  panel.innerHTML = `<button class="farm-close" type="button" aria-label="Close">&times;</button>
    <header><h3>${escapeHtml(farm.name)}</h3><div class="farm-where">${escapeHtml(where)}</div>
      ${farm.producers.size ? `<div class="farm-where">${escapeHtml([...farm.producers].join(", "))}</div>` : ""}</header>
    <div class="farm-about">
      <p class="farm-history">${escapeHtml(farm.history || "No history in the listings yet.")}</p>
      <div class="farm-profile"><div><b>What it is about</b><span>Coming soon</span></div><div><b>Great if looking for</b><span>Coming soon</span></div></div>
    </div>
    <div class="farm-beans">${beanList(farm)}${farm.cafes.length ? `<h4 class="farm-cafes">Cafes</h4>${cafeList(farm)}` : ""}</div>`;
  linkPins();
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
  const [, title, icon] = DESIGNS.find(d => d[0] === name) || DESIGNS[0];
  designButton.innerHTML = toolIcon(icon);
  designButton.title = title;
  designButton.setAttribute("aria-label", title);
  draw();
}

const designButton = document.getElementById("farmDesign");
designButton.onclick = () => {
  const next = (DESIGNS.findIndex(d => d[0] === design) + 1) % DESIGNS.length;
  setDesign(DESIGNS[next][0]);
  refit();
};
const worldButton = document.getElementById("farmReset");
worldButton.innerHTML = toolIcon(WORLD_ICON);
worldButton.onclick = () => {
  stop();
  clearAll();
  setRegions([]);
  goHome();
};

// The whole coffee belt, or everywhere there is a cafe.
function goHome() {
  shown = mode === "cafes" ? () => fit(farms.map(f => f.x), farms.map(f => f.y), 1.8, 8)
    : () => fit([WORLD_VIEW.x, WORLD_VIEW.x + WORLD_VIEW.w], [-4], 1, WORLD_VIEW.w);
  glide(shown());
}

const modeButtons = document.querySelectorAll("#farmMode button");
function showMode() {
  for (const button of modeButtons) button.setAttribute("aria-pressed", button.dataset.mode === mode);
  roasterMenu.hidden = mode === "cafes";  // cafes are not tied to roasters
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
  [world, cafes] = await (worldLoad ||= Promise.all(["world.json", "cafes.json"].map(file => fetch(file).then(response => response.json()))));
  if (wanted) mode = "farms";
  farms = mode === "cafes" ? cafePins() : collect();
  showMode();
  regions = [];
  build();
  renderRoasters();
  renderPinMenu();
  renderPanel();
  setDesign(design);
  if (first && mode === "cafes") goHome();
  const farm = wanted && farms.find(f => f.beans.some(b => b.id === wanted));
  if (!farm) return;
  wanted = null;
  if (!visible(farm)) trace(null);
  press(farm);
};
})();
