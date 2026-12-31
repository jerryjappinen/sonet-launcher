/*
 * The home page's reel of home screens. The one in the middle sets the site's colors, which are remembered
 * on this device (the layout applies them on every page). Swiping is the browser's own scrolling.
 */
const root = document.documentElement
const reel = document.querySelector('.reel')
const slides = [...reel.querySelectorAll('.slide')]
const dots = [...document.querySelectorAll('.dots button')]
const calm = matchMedia('(prefers-reduced-motion: reduce)')

let current = Math.max(0, slides.findIndex(slide => slide.dataset.color === root.dataset.color))
// Where a tap is taking the reel: those it passes on the way aren't picked.
let target = null

const place = slide => slide.offsetLeft + slide.offsetWidth / 2 - reel.clientWidth / 2

function pick(index) {
  current = index
  const { color } = slides[index].dataset
  slides.forEach((slide, i) => slide.setAttribute('aria-current', i === index))
  dots.forEach((dot, i) => dot.setAttribute('aria-current', i === index))
  if (root.dataset.color !== color) root.dataset.color = color
}

function save() {
  try { localStorage.setItem('sonet-color', slides[current].dataset.color) } catch { /* Not allowed to. */ }
}

/** How far each phone is from the middle, for the style: 0 there, 1 for the next one, -1 for the one before. */
function arrange() {
  const step = slides[1].offsetLeft - slides[0].offsetLeft
  const from = slides.map(slide => (place(slide) - reel.scrollLeft) / step)
  const away = from.map(Math.abs)
  slides.forEach((slide, i) => {
    slide.style.setProperty('--from', from[i].toFixed(3))
    // Those that have faded out can't be tapped or focused either.
    slide.style.visibility = from[i] > 4.99 ? 'hidden' : ''
  })
  return away.indexOf(Math.min(...away))
}

function goTo(index) {
  target = index
  pick(index)
  save()
  reel.scrollTo({ left: place(slides[index]), behavior: calm.matches ? 'instant' : 'smooth' })
}

/** Goes on by one, or shows that there are no more that way: it starts to move, and comes back. */
function goBy(by) {
  if (slides[current + by]) return goTo(current + by)
  if (calm.matches) return
  // Only the picture, as moving what the reel stops at could scroll it.
  slides[current].querySelector('img').animate(
    { translate: ['0', `${by * -1.25}rem`, `${by * 0.3}rem`, '0'], offset: [0, 0.35, 0.72, 1], easing: 'ease-in-out' },
    { duration: 260 }
  )
}

reel.addEventListener('scroll', () => {
  const nearest = arrange()
  if (target === nearest) target = null
  if (target !== null || nearest === current) return
  pick(nearest)
  save()
}, { passive: true })
// Taken over by a finger or a wheel on its way.
for (const type of ['touchstart', 'wheel']) reel.addEventListener(type, () => { target = null }, { passive: true })

// Browsers don't scroll by dragging with a mouse.
let drag = null
reel.addEventListener('pointerdown', event => {
  if (event.pointerType !== 'mouse' || event.button !== 0) return
  drag = { x: event.clientX, left: reel.scrollLeft, from: current, moved: false }
})
addEventListener('pointermove', event => {
  if (!drag) return
  const by = event.clientX - drag.x
  if (!drag.moved && Math.abs(by) < 6) return
  if (!drag.moved) reel.classList.add('dragged')
  drag.moved = true
  target = null
  reel.scrollLeft = drag.left - by
})
function drop(event) {
  if (!drag) return
  const { moved, from, x } = drag
  drag = null
  if (!moved) return
  // A short, quick drag is enough for the next one.
  const by = event.clientX - x
  const next = current === from && Math.abs(by) > 40 ? from - Math.sign(by) : current
  goTo(Math.min(slides.length - 1, Math.max(0, next)))
  // The click that comes with letting go isn't a tap. It comes right after this.
  setTimeout(() => reel.classList.remove('dragged'))
}
addEventListener('pointerup', drop)
addEventListener('pointercancel', drop)

// A tap on the one in the middle goes to the next.
slides.forEach((slide, i) => {
  // Each is on top of those after it.
  slide.style.zIndex = slides.length - i
  slide.addEventListener('click', () => {
    if (reel.classList.contains('dragged')) return
    if (i === current) goBy(1)
    else goTo(i)
  })
})
dots.forEach((dot, i) => dot.addEventListener('click', () => goTo(i)))
document.querySelector('.showcase').addEventListener('keydown', event => {
  const by = { ArrowLeft: -1, ArrowRight: 1 }[event.key]
  if (!by) return
  event.preventDefault()
  goBy(by)
})

/** Where it should be, without moving there: at first, and when the window changes size. */
function settle() {
  target = current
  reel.scrollTo({ left: place(slides[current]), behavior: 'instant' })
  arrange()
}
new ResizeObserver(settle).observe(reel)
pick(current)
settle()
