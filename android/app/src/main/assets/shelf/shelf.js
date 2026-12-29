// The animated shelf: a greenhouse where For you is seed packets, the Wish list potted coffee plants and Purchased
// plants in bloom, and a tapped one opens its page in the almanac. In the code each is a "bag". An experiment, off unless
// turned on in Settings. The Mac page and the phone app (in a WebView) both use this file.
//
// createShelf(root, flavours, on) draws into `root`; `update(shelves)` shows
//   [{ key, name, empty, bags: [{ id, title, roaster, flavour, tag, tone, out, ask }] }]
// `on` is told about: drop(id, from, to, ids of the shelf it is now on), shuffle(), act(id, a button of the almanac page:
// heart, bag, up, down, map or shop), and if it wants, lift() and opened(whether a page is open). on.entry(id) gives
// the page: { title, roaster, flavour, where, process, roast, price, notes, out, hearted, purchased, vote, onMap, why: [{ text, tone }] }.
// It moves even with Reduce Motion on: whoever turned the setting on asked for it.
window.createShelf = (root, flavours, on) => {
  const HEAD = 56, PLANK = 22;                               // px: the sign above a group's first shelf; a plank's height
  const HOLD = 260;                                          // ms a finger holds a bag before it comes along
  const TAKES = { picks: [], wish: ["picks", "wish"], tried: ["picks", "wish"] };    // where a shelf's bags may come from
  const SHUFFLE = '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M3 7h3c5 0 6 10 11 10h4M3 17h3c2 0 3.300-1.500 4.400-3.500M13.500 9C14.500 7.700 15.600 7 17 7h4M18 4l3 3-3 3M18 14l3 3-3 3"/></svg>';
  const clean = text => String(text ?? "").replace(/[&<>"]/g, c => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;" })[c]);

  root.classList.add("cabinet");
  const wood = document.createElement("div");
  root.append(wood);
  const bags = new Map();      // key: { el, body, html, x, y }
  let shelves = [];
  let size = null;             // the grid, worked out from the width
  let press = null;            // a pointer that is down on a bag
  let held = null;             // the bag being dragged
  let waiting = null;          // news that came during a drag

  function measure() {
    const width = root.clientWidth, small = width < 560;
    const cols = Math.max(3, Math.floor((width - 16) / (small ? 98 : 112)));
    const cell = (width - 16) / cols, w = Math.min(small ? 90 : 96, cell - 8), h = w * 1.4;
    return { width, cols, cell, w, h, row: h + 30 + PLANK };
  }

  // ---- the drawings: one little character per flavour, on a coffee plant ----

  const INK = "#33201a";
  const ring = (n, r, draw) => Array.from({ length: n }, (_, i) => { const t = i / n * 2 * Math.PI; return draw(50 + r * Math.sin(t), 40 - r * Math.cos(t), t * 180 / Math.PI); }).join("");
  // What makes each flavour's head its own: [behind the head, on the head].
  const HEADS = {
    berry: c => [ring(9, 17, (x, y) => `<circle cx="${x}" cy="${y}" r="8" fill="${c}"/>`), '<path d="M40 21Q50 10 60 21L50 26Z" fill="#5f9e3f"/>'],
    dried_fruit: () => ["", '<path d="M34 28Q40 24 44 28M57 25Q63 27 65 32M33 50Q37 55 42 56M60 56Q65 54 67 49" fill="none"/>'],
    other_fruit: () => ["", '<path d="M50 19Q45 24 48 30" fill="none"/><path d="M50 19Q58 7 69 13Q63 23 50 19Z" fill="#5f9e3f"/>'],
    citrus: c => [`<circle cx="50" cy="40" r="25" fill="${c}"/>`, `<circle cx="50" cy="40" r="19.500" fill="#f2f0a8" stroke="none"/>${ring(8, 13, (x, y) => `<path d="M50 40L${x} ${y}" stroke="#d5d86a" stroke-width="2"/>`)}`],
    fermented: c => [[[30, 30], [70, 30], [33, 52], [67, 52], [50, 61], [50, 18]].map(([x, y]) => `<circle cx="${x}" cy="${y}" r="11" fill="${c}"/>`).join(""), ""],
    roasted: () => ["", '<path d="M50 20Q43 26 50 31" fill="none"/><path d="M36 14q-4-4 0-8M50 12q-4-4 0-8M64 14q-4-4 0-8" fill="none" stroke="#a8968a"/>'],
    spice: c => [`<path d="M28 34Q24 16 36 20Q40 4 50 14Q62 2 64 20Q77 16 72 34Z" fill="${c}"/>`, ""],
    nutty_cocoa: () => ["", '<path d="M27 34Q28 15 50 14Q72 15 73 34Q50 26 27 34Z" fill="#b98250"/><path d="M50 14V7M38 19l5 9M62 19l-5 9" fill="none"/>'],
    sweet: c => [`<path d="M32 40L12 27Q17 40 12 53ZM68 40L88 27Q83 40 88 53Z" fill="${c}"/>`, '<path d="M37 24Q32 30 31 37M46 20Q40 22 38 27" fill="none" stroke="#fff" stroke-width="4"/>'],
    floral: c => [ring(8, 19, (x, y, t) => `<ellipse cx="${x}" cy="${y}" rx="8" ry="11" transform="rotate(${t} ${x} ${y})" fill="${c}"/>`), '<circle cx="50" cy="40" r="17" fill="#ffe08a"/>'],
  };
  const LEAF = (x, y, turn, size = 1) => `<g transform="translate(${x} ${y}) rotate(${turn}) scale(${size})"><path d="M0 0Q8 -13 27 -8Q21 7 0 0Z" fill="#4f9a45"/><path d="M3 -1Q12 -5 20 -6" fill="none" stroke="#2f6b2e" stroke-width="1.8"/></g>`;
  const FLOWER = (x, y) => `<g transform="translate(${x} ${y})" stroke-width="1.5">${[0, 72, 144, 216, 288].map(t => `<ellipse cx="0" cy="-5" rx="3" ry="5" transform="rotate(${t})" fill="#fff"/>`).join("")}<circle r="2.500" fill="#f5c542"/></g>`;

  function face(mood) {
    if (mood === "asleep") return '<path d="M38 41q4 4 8 0M54 41q4 4 8 0M47 50h6" fill="none"/><text x="70" y="22" font-size="13" font-weight="700" fill="#33201a" stroke="none" class="plant-z">z</text>';
    const mouth = { happy: '<path d="M42 47Q50 58 58 47Z" fill="#8c2f2f"/>', sad: '<path d="M43 53Q50 46 57 53" fill="none"/>', curious: '<ellipse cx="50" cy="51" rx="3.500" ry="4" fill="#8c2f2f"/>', calm: '<path d="M43 48Q50 54 57 48" fill="none"/>' }[mood];
    return `<g class="plant-eyes"><ellipse cx="42" cy="38" rx="5.500" ry="7" fill="#fff" stroke-width="2"/><ellipse cx="58" cy="38" rx="5.500" ry="7" fill="#fff" stroke-width="2"/><circle cx="43.500" cy="39" r="2.800" fill="${INK}" stroke="none"/><circle cx="56.500" cy="39" r="2.800" fill="${INK}" stroke="none"/></g>${mouth}`;
  }

  // stage: "seed" (For you), "plant" (Wish list), "bloom" (Purchased).
  function plant(flavour, stage, mood, id) {
    const color = flavours.find(f => f.key === flavour)?.color || "#9b7350", [behind, front] = HEADS[flavour]?.(color) || ["", '<path d="M50 20Q43 26 50 31" fill="none"/>'];
    const head = `${behind}<circle cx="50" cy="40" r="21" fill="${color}"/>${front}${face(mood)}`;
    let beat = 0;
    for (const c of id) beat = (beat * 31 + c.charCodeAt(0)) % 2600;       // each one sways in its own time
    const body = stage === "seed" ? `${LEAF(50, 21, -25, .8)}<g transform="translate(100 0) scale(-1 1)">${LEAF(50, 21, -25, .8)}</g><g transform="translate(12 14) scale(.76)">${head}</g>`
      : `<path d="M50 60Q46 70 50 84" fill="none" stroke="${INK}" stroke-width="9"/><path d="M50 60Q46 70 50 84" fill="none" stroke="#4f9a45" stroke-width="4.500"/>
        ${LEAF(50, 76, -8)}<g transform="translate(100 0) scale(-1 1)">${LEAF(50, 76, -8)}</g>${stage === "bloom" ? `${LEAF(52, 66, -38, .8)}<g transform="translate(100 0) scale(-1 1)">${LEAF(48, 66, -38, .8)}</g>` : ""}
        <g transform="${stage === "bloom" ? "translate(-3 -4) scale(1.06)" : "translate(6 8) scale(.88)"}">${head}</g>${stage === "bloom" ? FLOWER(22, 70) + FLOWER(79, 72) + FLOWER(83, 56) : ""}`;
    return `<g class="plant" style="animation-delay:-${beat}ms"><g class="plant-grow">${body}</g></g>`;
  }
  const svg = (box, inside) => `<svg viewBox="${box}" stroke="${INK}" stroke-width="2.500" stroke-linejoin="round" stroke-linecap="round" aria-hidden="true">${inside}</svg>`;

  const STAGE = { picks: "seed", wish: "plant", tried: "bloom" };
  const moodOf = (bag, stage) => stage === "bloom" ? (bag.ask ? "curious" : bag.tone === "down" ? "sad" : "happy") : bag.out ? "asleep" : "calm";

  // A seed packet, or a pot with the plant in it.
  function art(bag, shelf) {
    const stage = STAGE[shelf], one = plant(bag.flavour, stage, moodOf(bag, stage), bag.id);
    return (stage === "seed"
      ? svg("0 0 100 140", `<path d="M7 9l6-5 6 5 6-5 6 5 6-5 6 5 7-5 6 5 6-5 6 5 6-5 6 5 7-5 6 5V136H7Z" fill="#d9b45c"/><rect x="13" y="15" width="74" height="60" rx="3" fill="#a9dcf0"/><path d="M13 62Q32 52 50 61T87 58V75H13Z" fill="#79b851"/>${one}`)
      : svg("0 0 100 140", `${one}<path d="M9 86H91L84 136Q50 141 16 136Z" fill="#c8693c"/><path d="M5 77H95V89H5Z" fill="#dc7f4d"/><path d="M12 80.500H60" stroke="#ffffff70" stroke-width="2.500"/>`))
      + `<span class="bag-label"><span class="bag-roaster">${clean(bag.roaster)}</span><span class="bag-title">${clean(bag.title)}</span></span>`
      + (bag.out ? '<span class="bag-out">Sold out</span>' : "") + (bag.ask ? '<span class="bag-ask">How was it?</span>' : "");
  }

  // ---- the almanac page of one coffee ----

  const page = document.createElement("div");
  page.className = "almanac";
  page.hidden = true;
  document.body.append(page);
  let reading = null;        // the id on the open page
  const ICONS = {
    heart: '<path d="M20.6 5.7a5.3 5.3 0 0 0-7.500 0L12 6.800l-1.100-1.100a5.3 5.3 0 0 0-7.500 7.500L12 21l8.600-7.800a5.3 5.3 0 0 0 0-7.500Z"/>',
    bag: '<path d="M5 8h14l1 13H4z"/><path d="M8.500 11V7a3.500 3.500 0 0 1 7 0v4"/>',
    up: '<path d="M12 3 21 13h-5v8H8v-8H3z"/>', down: '<path d="M12 21 3 11h5V3h8v8h5z"/>',
    map: '<path d="M20 10c0 6-8 12-8 12s-8-6-8-12a8 8 0 0 1 16 0"/><circle cx="12" cy="10" r="3"/>',
  };
  function read(id) {
    const was = reading, entry = id && on.entry(id);
    reading = entry ? id : null;
    page.hidden = !entry;
    if (!was !== !reading) on.opened?.(!!reading);
    if (!entry) return;
    const stage = entry.purchased ? "bloom" : entry.hearted ? "plant" : "seed";
    const mood = moodOf({ out: entry.out, ask: !entry.vote, tone: entry.vote < 0 ? "down" : "up" }, stage);
    const button = (act, name, pressed) => `<button type="button" data-act="${act}" class="${act}" ${pressed === undefined ? "" : `aria-pressed="${pressed}"`} title="${name}" aria-label="${name}"><svg viewBox="0 0 24 24" aria-hidden="true">${ICONS[act]}</svg></button>`;
    const facts = [["Origin", entry.where], ["Flavour", flavours.find(f => f.key === entry.flavour)?.name], ["Process", entry.process], ["Roast", entry.roast], ["Price", entry.price]].filter(([, value]) => value);
    page.innerHTML = `<div class="almanac-page ${was === id ? "same" : ""}" role="dialog" aria-label="${clean(entry.title)}">
      <button class="almanac-close" type="button" data-act="close" title="Close" aria-label="Close"><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M6 6l12 12M18 6 6 18"/></svg></button>
      <div class="almanac-scene" data-stage="${stage}">${svg("0 0 100 92", `${plant(entry.flavour, stage, mood, id)}${stage === "seed" ? "" : '<path d="M30 84Q50 78 70 84L74 92H26Z" fill="#6b4226"/>'}`)}${entry.out ? '<span class="bag-out">Sold out</span>' : ""}</div>
      <h2><small>${clean(entry.roaster)}</small>${clean(entry.title)}</h2>
      <dl>${facts.map(([name, value]) => `<dt>${name}</dt><dd>${clean(value)}</dd>`).join("")}</dl>
      ${entry.notes ? `<p>Tastes of ${clean(entry.notes)}.</p>` : ""}
      ${entry.why?.length ? `<ul>${entry.why.map(one => `<li class="${one.tone}">${clean(one.text)}</li>`).join("")}</ul>` : ""}
      ${entry.purchased && !entry.vote ? "<b>How was it?</b>" : ""}
      <div class="almanac-buttons">${button("heart", entry.hearted ? "Remove from Wish list" : "Add to Wish list", entry.hearted)}${button("bag", entry.purchased ? "Not purchased after all" : "Mark as purchased", entry.purchased)}${button("up", "Upvote", entry.vote > 0)}${button("down", "Downvote", entry.vote < 0)}${
        entry.onMap ? button("map", "Show on map") : ""}<button type="button" data-act="shop" class="shop">Shop</button></div></div>`;
  }
  page.addEventListener("click", event => {
    const act = event.target.closest("[data-act]")?.dataset.act;
    if (event.target === page || act === "close") read(null);
    else if (act) on.act(reading, act);
  });
  window.addEventListener("keydown", event => { if (event.key === "Escape" && reading) read(null); });

  // Works out every group's shelves and every bag's place. While a bag is dragged, `shown` has a gap for it.
  function lay(still = false) {
    size = measure();
    if (size.width < 50) return;
    let y = 0, html = "";
    const used = new Set();
    for (const shelf of shelves) {
      const count = Math.max(shelf.shown.length, shelf.bags.length), rows = Math.max(1, Math.ceil(count / size.cols));
      shelf.top = y;
      shelf.height = HEAD + rows * size.row;
      html += `<div class="shelf-section" data-key="${shelf.key}"><div class="shelf-wall" style="top:${y}px;height:${shelf.height}px"><div class="shelf-sign">${clean(shelf.name)}<b>${shelf.bags.length || ""}</b></div>${
        shelf.key === "picks" ? `<button class="shelf-shuffle" type="button" title="Another selection" aria-label="Another selection">${SHUFFLE}</button>` : ""}${
        shelf.bags.length ? "" : `<div class="shelf-empty" style="top:${HEAD + size.h / 2}px">${clean(shelf.empty)}</div>`}</div>`;
      for (let r = 0; r < rows; r++) {
        const tags = shelf.bags.slice(r * size.cols, (r + 1) * size.cols).map((bag, c) => bag.tag
          ? `<span class="shelf-tag ${bag.tone || ""}" style="left:${8 + (c + .5) * size.cell}px">${clean(bag.tag)}</span>` : "").join("");
        html += `<div class="shelf-plank" data-row="${r}" style="top:${y + HEAD + (r + 1) * size.row - PLANK - 14}px">${tags}</div>`;
      }
      html += "</div>";
      shelf.shown.forEach((bag, i) => {
        if (!bag) return;
        const key = used.has(bag.id) ? `${bag.id} 2` : bag.id;
        used.add(key);
        const at = { x: 8 + (i % size.cols + .5) * size.cell - size.w / 2, y: y + HEAD + (Math.floor(i / size.cols) + 1) * size.row - PLANK - 14 - size.h + 4 };
        let one = bags.get(key);
        if (!one) {
          const el = document.createElement("button");
          el.type = "button";
          el.className = "shelf-bag still";
          el.dataset.key = key;
          el.innerHTML = '<span class="bag-body"></span>';
          root.append(el);
          one = { el, body: el.firstChild, fresh: true };
          bags.set(key, one);
        }
        Object.assign(one, at, { id: bag.id, shelf: shelf.key, index: i });
        const inside = art(bag, shelf.key);
        if (one.html !== inside) { one.html = inside; one.body.innerHTML = inside; }
        one.el.setAttribute("aria-label", `${bag.title}, ${bag.roaster}${bag.out ? ", sold out" : ""}`);
        one.el.style.width = `${size.w}px`;
        one.el.style.height = `${size.h}px`;
        if (one === held?.bag) return;
        one.el.classList.toggle("still", still || !!one.fresh);
        one.el.style.translate = `${at.x}px ${at.y}px`;
      });
      y += shelf.height;
    }
    if (wood.dataset.html !== html) { wood.innerHTML = html; wood.dataset.html = html; }
    root.style.height = `${y + 18}px`;
    for (const [key, one] of bags) if (!used.has(key) && one !== held?.bag) {
      bags.delete(key);
      one.el.style.pointerEvents = "none";
      one.body.animate({ scale: [1, 1.12, 0], opacity: [1, 1, 0] }, { duration: 240, easing: "ease-in", fill: "forwards" }).onfinish = () => one.el.remove();
    }
    let n = 0;
    for (const one of bags.values()) if (one.fresh) { one.fresh = false; dropIn(one, Math.min(n++, 30) * 45); }
  }

  // ---- movement ----

  // A new bag falls from above, lands with a squash and settles.
  function dropIn(one, delay) {
    one.body.animate([
      { translate: "0 -170px", opacity: 0, easing: "cubic-bezier(.5, 0, .9, .6)" },
      { translate: "0 -110px", opacity: 1, offset: .2, easing: "cubic-bezier(.5, .2, .9, .6)" },
      { translate: "0 0", scale: "1 1", offset: .5 },
      { scale: "1.15 .82", offset: .63 }, { scale: ".95 1.07", offset: .8 }, { translate: "0 0", scale: "1 1", opacity: 1 },
    ], { duration: 680, delay, fill: "backwards" });
  }

  // A dropped bag lands: it squashes, the plank gives, the bags beside it hop and a few beans fly.
  function land(one, crumbs, grown) {
    if (grown) one.body.querySelector(".plant-grow").animate({ scale: [".2", "1.25", ".92", "1"] }, { duration: 620, easing: "ease-out" });
    one.body.animate({ scale: ["1 1", "1.18 .78", ".93 1.1", "1.03 .97", "1 1"] }, { duration: 460, easing: "ease-out" });
    const row = Math.floor(one.index / size.cols);
    wood.querySelector(`[data-key="${one.shelf}"] [data-row="${row}"]`)?.animate({ translate: ["0 0", "0 5px", "0 -2px", "0 0"] }, 380);
    for (const other of bags.values()) {
      const away = Math.abs(other.index - one.index);
      if (other === one || other.shelf !== one.shelf || Math.floor(other.index / size.cols) !== row || away > 3) continue;
      other.body.animate({ translate: ["0 0", `0 ${-16 / away}px`, "0 0"], rotate: ["0deg", `${(other.index < one.index ? -5 : 5) / away}deg`, "0deg"] }, { duration: 300, delay: away * 35, easing: "ease-out" });
    }
    for (let i = 0; i < crumbs; i++) {
      const crumb = document.createElement("i");
      crumb.className = "shelf-crumb";
      crumb.style.left = `${one.x + size.w / 2}px`;
      crumb.style.top = `${one.y + (crumbs > 8 ? size.h * .3 : size.h - 6)}px`;
      root.append(crumb);
      const dx = (Math.random() - .5) * 150, up = 30 + Math.random() * 60, turn = Math.random() * 500;
      crumb.animate([
        { translate: "0 0", easing: "cubic-bezier(.2, .7, .5, 1)" },
        { translate: `${dx * .5}px ${-up}px`, rotate: `${turn / 2}deg`, opacity: 1, offset: .4, easing: "cubic-bezier(.5, 0, .9, .6)" },
        { translate: `${dx}px ${size.h * .8}px`, rotate: `${turn}deg`, opacity: 0 },
      ], 700 + Math.random() * 300).onfinish = () => crumb.remove();
    }
  }

  const wiggle = one => one.body.animate({ rotate: ["0deg", "-5deg", "5deg", "-3deg", "0deg"] }, 480);
  setInterval(() => {
    if (held || document.hidden || !root.offsetParent || !bags.size) return;
    wiggle([...bags.values()][Math.floor(Math.random() * bags.size)]);
  }, 4000);

  // ---- picking up and dropping ----

  const local = event => { const box = root.getBoundingClientRect(); return { x: event.clientX - box.left - root.clientLeft, y: event.clientY - box.top - root.clientTop }; };

  // The shelf under the held bag and the place it would take there; null where it may not go.
  function target() {
    const cx = held.x + size.w / 2, cy = held.y + size.h / 2;
    const shelf = shelves.find(s => cy >= s.top && cy < s.top + s.height) || (cy < 0 ? shelves[0] : shelves.at(-1));
    if (shelf.key === held.from) { if (shelf.key !== "wish") return { shelf, index: held.index }; }
    else if (!TAKES[shelf.key].includes(held.from)) return { shelf, index: null };
    if (shelf.key === "tried") return { shelf, index: 0 };     // the newest one is always first
    const others = shelf.bags.filter(bag => bag.id !== held.id).length;
    const row = Math.max(0, Math.floor((cy - shelf.top - HEAD) / size.row)), col = Math.min(size.cols - 1, Math.max(0, Math.floor((cx - 8) / size.cell)));
    return { shelf, index: Math.min(others, row * size.cols + col) };
  }

  // Opens a gap where the bag would land.
  function makeRoom() {
    const { shelf, index } = held.target = target();
    const spot = `${shelf.key} ${index}`;
    if (spot === held.spot) return;
    held.spot = spot;
    for (const s of shelves) {
      s.shown = s.bags.filter(bag => bag.id !== held.id);
      if (index === null ? s.key === held.from : s === shelf) s.shown.splice(index ?? held.index, 0, null);
    }
    lay();
    for (const section of wood.children) section.classList.toggle("over", section.dataset.key === shelf.key && index !== null && shelf.key !== held.from);
  }

  function lift() {
    const one = press.bag, shelf = shelves.find(s => s.key === one.shelf);
    held = { bag: one, id: one.id, from: one.shelf, index: shelf.bags.findIndex(bag => bag.id === one.id), x: one.x, y: one.y,
      dx: press.at.x - one.x, dy: press.at.y - one.y, tilt: 0, last: performance.now(), pointer: press.pointer };
    one.el.classList.remove("still");
    one.el.classList.add("held");
    root.setPointerCapture?.(press.id);
    one.body.animate({ scale: ["1 1", ".94 1.12", "1.12 1.12"] }, { duration: 200, fill: "forwards", id: "lift" });
    on.lift?.();
    makeRoom();
    requestAnimationFrame(follow);
  }

  // The held bag trails the pointer and swings with its speed.
  function follow(now) {
    if (!held) return;
    const dt = Math.min(40, now - held.last) / 1000;
    held.last = now;
    const { clientY } = held.pointer, edge = 70;
    if (clientY < edge + 40) window.scrollBy(0, -Math.min(edge, edge + 40 - clientY) * 9 * dt);
    else if (clientY > innerHeight - edge) window.scrollBy(0, Math.min(edge, clientY - innerHeight + edge) * 9 * dt);
    const p = local(held.pointer), ease = 1 - Math.exp(-dt * 24);
    const vx = (p.x - held.dx - held.x) * ease;
    held.x += vx;
    held.y += (p.y - held.dy - held.y) * ease;
    held.tilt += (Math.max(-24, Math.min(24, vx * 1.7)) - held.tilt) * (1 - Math.exp(-dt * 12));
    held.bag.el.style.translate = `${held.x}px ${held.y}px`;
    held.bag.body.style.rotate = `${held.tilt}deg`;
    makeRoom();
    requestAnimationFrame(follow);
  }

  function drop(cancel) {
    const { bag, id, from, index: before } = held;
    const { shelf, index } = held.target, moved = !cancel && index !== null && (shelf.key !== from || index !== before);
    const news = waiting;
    held = waiting = null;
    if (moved) {
      const source = shelves.find(s => s.key === from), data = source.bags.find(b => b.id === id);
      source.bags = source.bags.filter(b => b.id !== id);
      shelf.bags = shelf.bags.filter(b => b.id !== id);
      shelf.bags.splice(index, 0, shelf.key === from ? data : { ...data, tag: "", ask: shelf.key === "tried" });
      if (shelf.key === "wish" || from === "wish") number();
    } else if (news) shelves = news;
    for (const s of shelves) s.shown = s.bags;
    bag.el.classList.remove("held");
    bag.el.classList.add("falling");
    lay();
    for (const section of wood.children) section.classList.remove("over");
    bag.body.style.rotate = "";
    for (const a of bag.body.getAnimations()) if (a.id === "lift") a.cancel();
    setTimeout(() => {
      bag.el.classList.remove("falling");
      if (!bags.has(bag.el.dataset.key)) return;
      if (index === null && !cancel) wiggle(bag); else land(bag, !moved ? 0 : shelf.key === "tried" ? 16 : 6, moved && shelf.key !== from);
    }, 220);
    if (moved) on.drop(id, from, shelf.key, shelf.bags.map(b => b.id));
  }
  const number = () => shelves.find(s => s.key === "wish").bags.forEach((bag, i) => { bag.tag = i + 1; });

  root.addEventListener("pointerdown", event => {
    const el = event.target.closest(".shelf-bag");
    if (!el || event.button !== 0 || press || held) return;
    press = { id: event.pointerId, bag: bags.get(el.dataset.key), at: local(event), pointer: event, x: event.clientX, y: event.clientY, touch: event.pointerType !== "mouse" };
    if (press.touch) press.timer = setTimeout(lift, HOLD);
  });
  window.addEventListener("pointermove", event => {
    if (event.pointerId !== press?.id) return;
    if (held) { held.pointer = event; return; }
    if (Math.hypot(event.clientX - press.x, event.clientY - press.y) < 6) return;
    if (press.touch) letGo(); else lift();     // a finger that moves at once is scrolling
  });
  function letGo() { clearTimeout(press?.timer); press = null; }
  let dragged = false;       // the click that follows a drag does not open the bag
  window.addEventListener("pointerup", event => {
    if (event.pointerId !== press?.id) return;
    dragged = !!held;
    if (held) { drop(false); setTimeout(() => { dragged = false; }); }
    letGo();
  });
  window.addEventListener("pointercancel", event => { if (event.pointerId === press?.id) { if (held) drop(true); letGo(); } });
  window.addEventListener("keydown", event => { if (event.key === "Escape" && held) { drop(true); letGo(); } });
  root.addEventListener("touchmove", event => { if (held) event.preventDefault(); }, { passive: false });
  root.addEventListener("contextmenu", event => { if (event.target.closest(".shelf-bag")) event.preventDefault(); });
  root.addEventListener("dragstart", event => event.preventDefault());

  root.addEventListener("click", event => {
    if (event.target.closest(".shelf-shuffle")) { on.shuffle(); return; }
    const one = bags.get(event.target.closest(".shelf-bag")?.dataset.key);
    if (!one || dragged) return;
    one.body.animate({ translate: ["0 0", "0 -20px", "0 0"], scale: ["1 1", "1.06 1.06", "1 1"] }, { duration: 260, easing: "ease-out" });
    read(one.id);
  });

  let width = 0;
  new ResizeObserver(() => { if (root.clientWidth !== width) { width = root.clientWidth; if (!held) lay(true); } }).observe(root);

  return {
    update(next) {
      next = next.map(shelf => ({ ...shelf, shown: shelf.bags }));
      if (held) { waiting = next; return; }
      shelves = next;
      lay();
      if (reading) read(reading);
    },
    close: () => read(null),
    // Closes the page; the next update drops every bag in again.
    clear() {
      read(null);
      if (held) return;
      for (const { el } of bags.values()) el.remove();
      bags.clear();
    },
  };
};
