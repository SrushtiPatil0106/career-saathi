import { useEffect, useRef, useState } from 'react'
import { ArrowUpRight, Menu, Moon, Sun, X } from 'lucide-react'

import { current } from '../api/client'

const nav = [
  ['home', 'Home'], ['careers', 'Career paths'], ['how', 'How it works'], ['faq', 'FAQs'],
]

function initialTheme() {
  try { return localStorage.getItem('theme') === 'dark' } catch { return false }
}

export function Brand() {
  return (
    <a href="/#home" className="brand" aria-label="PrepToPlaced">
      <img width="42" height="42" src="/mark.svg" alt="" />
      <span>PrepTo<span className="accent">Placed</span></span>
    </a>
  )
}

export default function Header() {
  const [dark, setDark] = useState(initialTheme)
  const [open, setOpen] = useState(false)
  const [active, setActive] = useState('home')
  const toggle = useRef(null)

  useEffect(() => {
    document.documentElement.dataset.theme = dark ? 'dark' : 'light'
    try { localStorage.setItem('theme', dark ? 'dark' : 'light') }
    catch { /* Browsers may block storage. Switching still works for this page. */ }
  }, [dark])

  useEffect(() => {
    function syncNav() {
      const atEnd = window.innerHeight + window.scrollY >= document.body.scrollHeight - 2
      const current = nav.filter(([id]) => document.getElementById(id).getBoundingClientRect().top <= 135)
      setActive(atEnd ? 'faq' : current.at(-1)?.[0] || 'home')
    }
    syncNav()
    window.addEventListener('scroll', syncNav, { passive: true })
    return () => window.removeEventListener('scroll', syncNav)
  }, [])

  function escapeMenu(event) {
    if (event.key === 'Escape' && open) {
      setOpen(false)
      toggle.current.focus()
    }
  }

  return (
    <header onKeyDown={escapeMenu} onClick={event => {
      if (event.target.closest('a')) setOpen(false)
    }}>
      <div className="wrap bar">
        <Brand />
        <div className="tools">
          <button className="icon-button" onClick={() => setDark(!dark)}
            aria-label={dark ? 'Switch to light mode' : 'Switch to dark mode'}>
            {dark ? <Sun size={21} /> : <Moon size={21} />}
          </button>
          <a className="guide" href={current()?'/app/dashboard':'/login'}>{current()?'Dashboard':'Sign in'} <ArrowUpRight size={17} /></a>
          <button className="icon-button mobile" ref={toggle}
            onClick={() => setOpen(!open)} aria-controls="navigation" aria-expanded={open}
            aria-label={open ? 'Close menu' : 'Open menu'}>
            {open ? <X /> : <Menu />}
          </button>
        </div>
        <nav id="navigation" className={open ? 'open' : ''} aria-label="Main">
          {nav.map(([id, title]) =>
            <a href={'#' + id} key={id} aria-current={id === active ? 'location' : undefined}>{title}</a>)}
          <a className="mobile" href={current()?"/app/dashboard":"/login"}>{current()?"Dashboard":"Sign in"}</a>
          <a className="mobile" href="/guide/index.html">Project guide <ArrowUpRight size={17} /></a>
        </nav>
      </div>
    </header>
  )
}
