import { ArrowRight, GraduationCap, Plus, Route, Search, ListChecks, Hammer } from 'lucide-react'
import { current } from '../api/client'
import Header, { Brand } from '../components/Header'
import ApiStatus from '../components/ApiStatus'
import CareerPaths from '../components/CareerPaths'

const steps = [
  [Search, 'Find a direction', 'Tell us what you enjoy and what you already know. Compare three suggested roles and choose your goal.'],
  [ListChecks, 'Make a study plan', 'Set your available study time and add exam dates. Get daily activities based on the skills you still need.'],
  [Hammer, 'Prepare for placements', 'Build projects, review your résumé, compare job descriptions and rehearse mock interviews.'],
]
const questions = [
  ['Can I explore without an account?', 'Yes. All ten career overviews and mini project ideas are public. Sign in to save your progress and get a personalised plan.'],
  ['What if I’m in my first year?', 'Start with a small part of a project. For example, sketch the timetable for the frontend project before writing any code. You can compare different roles at any stage of your degree.'],
  ['Are these recommendations personalised?', 'The public examples are general. When you complete your profile, PrepToPlaced compares your skills and interests with all ten paths. Skill coverage counts the requirements you meet. It does not predict employment.'],
  ['What does the API status mean?', 'It shows whether the last check reached our Java server. You can check again using the refresh button. The career cards stay available even when that check fails.'],
]

export default function Landing() {
  return (
    <div id="home">
      <a className="skip" href="#main">Skip to content</a>
      <Header />
      <main id="main">
        <section className="wrap hero">
          <div>
            <div className="badge"><GraduationCap size={19} /> For Indian college students</div>
            <h1>Find your path.<br />
              <span className="accent">Build your <span className="relative">future.
                <svg aria-hidden="true" className="swash" viewBox="0 0 204 18" fill="none">
                  <path d="M3 15Q88 -1 199 8Q122 -7 3 15Z" fill="#ffba26" stroke="#ffba26" strokeWidth="4" strokeLinejoin="round" />
                </svg>
              </span></span>
            </h1>
            <p>Find a career that fits your skills, follow a personalised roadmap and practise for placements.</p>
            <div className="actions">
              <a href={current()?'/app/dashboard':'/register'} className="primary">{current()?'My dashboard':'Build my plan'} <ArrowRight size={20} /></a>
              <a href="#careers" className="outline-link"><Route size={19} /> Explore careers</a>
            </div>
            <a className="hero-download" href="/guide/index.html">Downloads &amp; guide <ArrowRight size={14}/></a>
          </div>
          <img className="art" src="/student.png" alt="" width="1402" height="1122" fetchPriority="high" />
        </section>
        <CareerPaths />
        <section id="how" className="wrap section">
          <h2>From preparation to placement.</h2>
          <div className="mt-8 grid gap-9 md:grid-cols-3">
            {steps.map(([Icon, title, text], i) =>
              <article key={title}>
                <Icon className="accent" size={27} />
                <h3>{i + 1}. {title}</h3>
                <p>{text}</p>
              </article>)}
          </div>
        </section>
        <section id="faq" className="wrap section questions">
          <h2>Frequently asked questions</h2>
          <div>
            {questions.map(([title, text]) =>
              <details key={title}>
                <summary>{title}<Plus size={20} className="shrink-0" /></summary>
                <p>{text}</p>
              </details>)}
          </div>
        </section>
      </main>
      <footer>
        <div className="wrap flex flex-wrap items-center justify-between gap-5">
          <Brand />
          <a className="text-link" href="/guide/index.html">Downloads &amp; guide <ArrowRight size={16} /></a>
          <ApiStatus />
        </div>
      </footer>
    </div>
  )
}
