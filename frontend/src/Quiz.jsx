import { useEffect, useState } from 'react'
import { ClipboardCheck, ExternalLink } from 'lucide-react'
import api from './api/client'

export default function Quiz({ plan }) {
  if (!plan?.selected) return null
  return <SkillCheck key={plan.selected} career={plan.selected} />
}

function SkillCheck({ career }) {
  const [history, setHistory] = useState([])
  const [attempt, setAttempt] = useState(null)
  const [answers, setAnswers] = useState([])
  const [result, setResult] = useState(null)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(true)

  useEffect(() => {
    let active = true
    api.get('/skill-checks')
      .then(({ data }) => { if (active) setHistory(data) })
      .catch(err => { if (active) setError(err.message) })
      .finally(() => { if (active) setBusy(false) })
    return () => { active = false }
  }, [])

  async function run(action) {
    setBusy(true)
    setError('')
    try { await action() }
    catch (err) { setError(err.message) }
    finally { setBusy(false) }
  }

  function start() {
    run(async () => {
      const { data } = await api.post('/skill-checks', { career })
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
      {!attempt && <button type="button" className="btn" disabled={busy} onClick={start}>
        {history.length ? 'Take another check' : 'Start skill check'}
      </button>}
    </div>
    {busy && <p role="status">Loading skill check…</p>}
    {error && <p className="error" role="alert">{error}</p>}
    {attempt && <form className="pl-stack" onSubmit={submit}>
      {attempt.questions.map((question, i) =>
        <fieldset disabled={busy} key={i}>
          <legend className="mb-2 font-semibold">{i + 1}. {question.prompt}</legend>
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
        <h3 role="status">{result.correct} of 3 correct · {result.career}</h3>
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
