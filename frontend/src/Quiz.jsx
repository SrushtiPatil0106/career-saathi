import { useEffect, useRef, useState } from 'react'
import { ChevronDown, ClipboardCheck, ExternalLink, RotateCcw } from 'lucide-react'
import api from './api/client'
import './Quiz.css'

export default function Quiz({ plan }) {
  if (!plan?.selected) return null
  return <SkillCheck key={plan.selected} career={plan.selected} />
}

function Skills({ evidence, busy, start }) {
  const { skills, unfinished } = evidence
  const tried = skills.filter(item => item.answered > 0)
  const missed = skills.filter(item => item.latestCorrect === false)
  return <div className="pl-inset quiz-evidence">
    <div className="pl-between">
      <div>
        <h3>{tried.length} of {skills.length} skills practised</h3>
        {unfinished
          ? <p>Resume your three questions. Only submitted answers are saved.</p>
          : missed.length > 0
            ? <p>Review {missed.map(item => item.skill).join(', ')}. Practise up to three of these topics first, each with a different question.</p>
            : <p>Mixed rounds start with skills you haven’t tried, then revisit older topics.</p>}
      </div>
      {!unfinished && missed.length > 0 &&
        <button type="button" className="btn alt" disabled={busy} onClick={() => start(true)}>
          <RotateCcw size={16} aria-hidden="true" /> Practise missed skills
        </button>}
    </div>
    <details className="pl-details">
      <summary>Results by skill <ChevronDown size={17} aria-hidden="true" /></summary>
      <p>Totals include all completed checks for this career. Select a skill to open its study guide.</p>
      <ul className="quiz-topics">
        {skills.map(item => <li key={item.skill}>
          <a className="accent font-semibold hover:underline" href={item.resourceUrl}
            target="_blank" rel="noopener noreferrer">
            {item.skill} <ExternalLink size={13} className="inline" aria-label="Opens in a new tab" />
          </a>
          {item.answered > 0 ? <>
            <span>{item.correct} of {item.answered} correct</span>
            <b className={item.latestCorrect ? 'pl-success' : 'accent'}>
              {item.latestCorrect ? 'Last answer correct' : 'Last answer missed'}
            </b>
          </> : <span className="pl-muted">No answers yet</span>}
        </li>)}
      </ul>
    </details>
  </div>
}

const loadEvidence = career => api.get('/skill-checks/evidence', { params: { career } })

function SkillCheck({ career }) {
  const [evidence, setEvidence] = useState(null)
  const [reload, setReload] = useState(0)
  const focusTarget = useRef(null)
  const [history, setHistory] = useState([])
  const [attempt, setAttempt] = useState(null)
  const [answers, setAnswers] = useState([])
  const [result, setResult] = useState(null)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(true)

  useEffect(() => {
    let active = true
    Promise.all([api.get('/skill-checks'), loadEvidence(career)])
      .then(([recent, progress]) => {
        if (!active) return
        setHistory(recent.data)
        setEvidence(progress.data)
      })
      .catch(err => { if (active) setError(err.message) })
      .finally(() => { if (active) setBusy(false) })
    return () => { active = false }
  }, [career, reload])

  useEffect(() => {
    if (attempt || result) focusTarget.current?.focus()
  }, [attempt, result])

  async function run(action) {
    setBusy(true)
    setError('')
    try { await action() }
    catch (err) { setError(err.message) }
    finally { setBusy(false) }
  }

  function start(retryMissed = false) {
    run(async () => {
      const { data } = await api.post('/skill-checks', { career, retryMissed })
      setEvidence(current => ({ ...current, unfinished: true }))
      setAttempt(data)
      setAnswers(data.questions.map(() => null))
      setResult(null)
    })
  }

  function submit(event) {
    event.preventDefault()
    if (busy || answers.includes(null)) return
    run(async () => {
      const { data } = await api.put('/skill-checks/' + attempt.id + '/answers', { answers })
      setResult(data)
      setHistory(items => [data, ...items.filter(item => item.id !== data.id)].slice(0, 20))
      setAttempt(null)
      setEvidence(null)
      const progress = await loadEvidence(career)
      setEvidence(progress.data)
    })
  }

  function review(id) {
    run(async () => {
      const { data } = await api.get('/skill-checks/' + id)
      setResult(data)
    })
  }

  return <section className="panel pl-root pl-stack mt-5" aria-label="Skill check" aria-busy={busy}>
    <div className="pl-between">
      <div>
        <h2 className="pl-row"><ClipboardCheck className="accent" size={23} /> Skill check</h2>
        <p>Try three questions for {career}. Your practice score stays separate from your self-ratings.</p>
      </div>
      {!attempt && evidence && <button type="button" className="btn" disabled={busy} onClick={() => start()}>
        {evidence.unfinished ? 'Resume skill check' : evidence.skills.some(s => s.answered) ? 'Start mixed check' : 'Start skill check'}
      </button>}
    </div>
    {busy && <p role="status">Loading skill check…</p>}
    {error && <p className="error" role="alert">{error}</p>}
    {error && !evidence && <button className="btn alt" type="button" disabled={busy}
      onClick={() => { setError(''); setBusy(true); setReload(n => n + 1) }}>Reload results</button>}
    {!attempt && evidence && <Skills evidence={evidence} busy={busy} start={start} />}
    {attempt && <form className="pl-stack quiz-check" onSubmit={submit}>
      <h3 ref={focusTarget} tabIndex={-1}>Answer all three questions</h3>
      {attempt.questions.map((question, i) =>
        <fieldset disabled={busy} key={i}>
          <legend className="mb-2 font-semibold">
            <span className="pl-tag mr-2">{question.skill}</span> {i + 1}. {question.prompt}
          </legend>
          <div className="grid gap-2 sm:grid-cols-3">
            {question.options.map((option, j) =>
              <label key={j} className="flex cursor-pointer items-center gap-2 rounded-xl border p-3"
                style={{ borderColor: answers[i] === j ? 'var(--accent)' : 'var(--line)',
                  background: answers[i] === j ? 'var(--tint)' : undefined }}>
                <input type="radio" name={'question-' + i} required value={j} checked={answers[i] === j}
                  style={{ accentColor: 'var(--accent)', width: 16, height: 16, flexShrink: 0 }}
                  onChange={() => setAnswers(old => old.map((answer, k) => k === i ? j : answer))} />
                <span>{option}</span>
              </label>)}
          </div>
        </fieldset>)}
      <div className="pl-row">
        <button type="submit" className="btn" disabled={busy || answers.includes(null)}>Check answers</button>
        <button type="button" className="btn alt" disabled={busy} onClick={() => setAttempt(null)}>Close</button>
        <span className="pl-muted" role="status">{answers.filter(a => a !== null).length} of 3 answered</span>
      </div>
    </form>}
    {result && <div className="pl-stack">
      <div className="pl-between">
        <h3 role="status" ref={focusTarget} tabIndex={-1}>{result.correct} of 3 correct · {result.career}</h3>
        <button type="button" className="btn alt" onClick={() => setResult(null)}>Close review</button>
      </div>
      {result.reviews.map(item =>
        <div key={item.skill} className="pl-stack pl-compact">
          <b className={item.correct ? 'pl-success' : 'accent'}>{item.skill} · {item.correct ? 'Correct' : 'Revise'}</b>
          <div>{item.prompt}</div>
          {!item.correct && <p>Your answer was {item.response}.</p>}
          <p><b>{item.expected}</b> — {item.explanation}</p>
          <a href={item.resourceUrl} className="accent pl-row w-fit font-semibold hover:underline"
            target="_blank" rel="noopener noreferrer">Review {item.skill} <ExternalLink size={14} /></a>
        </div>)}
    </div>}
    {!attempt && history.length > 0 && <details>
      <summary>Recent checks ({history.length})</summary>
      <div className="pl-stack pl-compact pb-3">
        {history.map(item => <div key={item.id} className="pl-between">
          <div><b>{item.career}</b> · {item.correct}/3
            <p>{new Date(item.submittedAt).toLocaleString('en-IN', { dateStyle: 'medium', timeStyle: 'short' })}</p>
          </div>
          <button type="button" className="btn alt" disabled={busy}
            onClick={() => review(item.id)}>Review answers</button>
        </div>)}
      </div>
    </details>}
  </section>
}
