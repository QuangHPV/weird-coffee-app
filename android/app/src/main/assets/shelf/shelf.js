// The animated shelf: For you, Wish list and Purchased as coffee bags on wooden shelves. An experiment, off unless
// turned on in Settings. The Mac page and the phone app (in a WebView) both use this file.
//
// createShelf(root, flavours, on) draws into `root`; `update(shelves)` shows
//   [{ key, name, empty, bags: [{ id, title, roaster, flavour, tag, tone, out, ask }] }]
// `on` is told about: open(id), drop(id, from, to, ids of the shelf it is now on), shuffle() and lift() (optional).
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
    const cell = (width - 16) / cols, w = Math.min(small ? 90 : 96, cell - 8), h = w * 1.3;
    return { width, cols, cell, w, h, row: h + 30 + PLANK };
  }

  // A bag seen from the front, cartoon outlines like the map's pins. A purchased one is open, with beans at the top.
  function art(bag, open) {
    const f = flavours.find(f => f.key === bag.flavour), color = f?.color || "#8a7565";
    const top = open
      ? `<path d="M12 22Q50 8 88 22L86 32Q50 42 14 32Z" fill="#4a2b1a"/><g fill="#8a5a34" stroke-width="2"><ellipse cx="32" cy="22" rx="8" ry="6"/><ellipse cx="50" cy="19" rx="8" ry="6"/><ellipse cx="68" cy="22" rx="8" ry="6"/></g><path d="M12 22Q50 40 88 22L87 34Q50 50 13 34Z" fill="${color}"/>`
      : `<path d="M13 6H87V24H13Z" fill="${color}"/><path d="M13 6H87V24H13Z" fill="#00000030" stroke="none"/><path d="M9 17H91" stroke-width="5"/>`;
    return `<svg viewBox="0 0 100 130" stroke="#33201a" stroke-width="3" stroke-linejoin="round" stroke-linecap="round" aria-hidden="true">
      <path d="M13 23H87L93 120Q50 132 7 120Z" fill="${color}"/><path d="M17 27L12 117" stroke="#ffffff70" stroke-width="4"/>${top}
      ${f ? `<g transform="translate(40 ${open ? 27 : 26}) scale(.86)" fill="none" stroke="#fff" stroke-width="2.4">${f.icon}</g>` : ""}</svg>
      <span class="bag-label"><span class="bag-roaster">${clean(bag.roaster)}</span><span class="bag-title">${clean(bag.title)}</span></span>
      ${bag.out ? '<span class="bag-out">Sold out</span>' : ""}${bag.ask ? '<span class="bag-ask">How was it?</span>' : ""}`;
  }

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
        const inside = art(bag, shelf.key === "tried");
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
  function land(one, crumbs) {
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
      crumb.style.top = `${one.y + (crumbs > 8 ? size.h * .15 : size.h - 6)}px`;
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
      if (index === null && !cancel) wiggle(bag); else land(bag, !moved ? 0 : shelf.key === "tried" && from !== "tried" ? 16 : 6);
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
    on.open(one.id);
  });

  let width = 0;
  new ResizeObserver(() => { if (root.clientWidth !== width) { width = root.clientWidth; if (!held) lay(true); } }).observe(root);

  return {
    update(next) {
      next = next.map(shelf => ({ ...shelf, shown: shelf.bags }));
      if (held) { waiting = next; return; }
      shelves = next;
      lay();
    },
    // The next update drops every bag in again.
    clear() {
      if (held) return;
      for (const { el } of bags.values()) el.remove();
      bags.clear();
    },
  };
};
