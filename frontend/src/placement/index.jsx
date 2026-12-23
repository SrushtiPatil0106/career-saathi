import { useEffect, useRef, useState } from 'react'
import {
  ArrowRight, Bookmark, BookmarkCheck, BriefcaseBusiness, Check, ChevronDown,
  CloudUpload, FileText, History, Layers, LoaderCircle, LockKeyhole, Sparkles, Trash2,
} from 'lucide-react'
import api from '../api/client'
import './placement.css'
import JobChecklist, { samplePosting } from './JobChecklist'

function message(error) {
  return error.response?.data?.detail || error.response?.data?.message ||
    (error.response?.status === 413 ? 'The document is too large. Choose a PDF under 2 MB.' :
      error.message || 'The request failed. Please try again.')
}

function Chips({ items, empty = 'None detected', tone = '' }) {
  return items.length ?
    <div className={'pl-chips ' + tone}>{items.map(item => <span key={item}>{item}</span>)}</div> :
    <p>{empty}</p>
}

function Lines({ items, ordered = false }) {
  const List = ordered ? 'ol' : 'ul'
  return items.length ? <List>{items.map((line, i) => <li key={i}>{line}</li>)}</List> :
    <p>No clear statement found. Check the original posting.</p>
}

function ModelNote({ result, requested }) {
  if (result.source === 'GEMINI') return (
    <div className="pl-ai">
      <h3><Sparkles size={18} /> Gemini suggestions</h3>
      <p className="whitespace-pre-wrap">{result.advice}</p>
      <small>Check every claim against the original before using it.</small>
    </div>
  )
  return requested ? <p className="notice">Gemini is unavailable. These suggestions use local rules.</p> : null
}

function SummaryHistory({ kind, openPlan, onRemove, disabled }) {
  const [records, setRecords] = useState([])
  const [error, setError] = useState('')
  const [removing, setRemoving] = useState('')

  const [more, setMore] = useState(false)
  const [loading, setLoading] = useState(true)
  const [request, setRequest] = useState({ offset: 0 })

  useEffect(() => {
    const abort = new AbortController()
    setLoading(true)
    const { offset } = request
    api.get('/placement/history/' + kind, { signal: abort.signal, params: {offset} })
      .then(({ data }) => {
        if (abort.signal.aborted) return
        setRecords(prior => offset ? [...new Map([...prior, ...data].map(item => [item.id, item])).values()] : data)
        setMore(data.length === 10)
        setError('')
      })
      .catch(error => { if (!abort.signal.aborted) setError(message(error)) })
      .finally(() => { if (!abort.signal.aborted) setLoading(false) })
    return () => abort.abort()
  }, [kind, request])

  async function remove(id) {
    if (kind === 'job' && !window.confirm('Delete this comparison and its saved preparation plan?')) return
    setRemoving(id)
    try {
      await api.delete('/placement/history/' + id)
      setRecords(records => records.filter(item => item.id !== id))
      if (kind === 'job') onRemove(id)
      setError('')
    } catch (error) { setError(message(error)) }
    finally { setRemoving('') }
  }
  return (
    <section className="panel pl-history">
      <h3><History size={19} /> Recent comparisons</h3>
      <p>{kind === 'job' ?
        'We save skill matches, preparation progress and review details. Your posting stays out of history.' :
        'We keep skill names and review details, never your original file or résumé text.'}</p>
      {error && <div role="alert" className="error">{error}</div>}
      {loading && <p role="status">Loading comparisons…</p>}
      {!loading && !error && records.length === 0 && <p className="pl-empty">Your first comparison will appear here.</p>}
      {records.map(item => (
        <div key={item.id} className="pl-row">
          <details className="grow">
            <summary>
              <span>{item.career}<small>{new Date(item.createdAt).toLocaleString('en-IN')} · {item.gaps.length} gaps</small></span>
              <ChevronDown size={18} />
            </summary>
            <h4>{kind === 'job' ? 'Also in your profile' : 'In the document'}</h4>
            <Chips items={item.found} tone="met" />
            <h4>{kind === 'job' ? 'Missing from your profile' : 'Role skills not found'}</h4>
            <Chips items={item.gaps} />
            {kind === 'job' && item.hasPlan &&
              <button type="button" className="btn alt mt-4" disabled={disabled || !!removing} onClick={() => openPlan(item.id)}>
                Open preparation plan <ArrowRight size={16} />
              </button>}
          </details>
          <button className="pl-remove" aria-label={'Delete comparison from ' + new Date(item.createdAt).toLocaleString('en-IN')}
            disabled={!!removing || disabled || loading} onClick={() => remove(item.id)}><Trash2 size={17} /></button>
        </div>
      ))}
      {(more || error) && <button className="text-link mt-4" disabled={disabled || !!removing || loading}
        onClick={() => setRequest({ offset: error ? 0 : records.length })}>
        {error ? 'Reload comparisons' : 'Show older comparisons'}
      </button>}
    </section>
  )
}

function ResumeFindings({ comparison }) {
  return <>
    <h4>Skills detected in your résumé</h4>
    <Chips items={comparison.found} tone="met" />
    <h4>Target skills missing from the text</h4>
    <Chips items={comparison.gaps} empty="All target skill names were found." />
    <p className="mt-2">Include a skill only if you can explain how you used it.</p>
    <h4>Improvements to make</h4>
    <Lines items={comparison.suggestions} />
    <h4>Writing check</h4>
    {comparison.revisions.length === 0 &&
      <p>No matches for common spelling, repetition or phrasing issues in our limited checks. Proofread the original before sending it.</p>}
    {comparison.revisions.map((edit, i) =>
      <div className="pl-edit" key={i}>
        <p><b>Original</b> · {edit.before}</p>
        <div><ArrowRight size={16} /> {edit.after}</div>
        <small className="mt-2">{edit.explanation}</small>
      </div>)}
  </>
}

function JobFindings({ comparison }) {
  return <>
    <h4>Required skills</h4><Chips items={comparison.mandatory} />
    <h4>Preferred skills</h4><Chips items={comparison.preferred} />
    <h4>Other skills mentioned</h4><Chips items={comparison.mentioned} />
    <h4>Also in your profile</h4><Chips items={comparison.found} tone="met" />
    <h4>Missing from your profile</h4><Chips items={comparison.gaps} />
    {comparison.preparation.length > comparison.gaps.length && <>
      <h4>Before your interview</h4>
      <Lines items={comparison.preparation.slice(comparison.gaps.length)} />
    </>}
    {['qualifications', 'experience', 'responsibilities'].map(field =>
      <div key={field}><h4 className="capitalize">{field}</h4><Lines items={comparison[field]} /></div>)}
  </>
}

function Analyser({ kind, plan, go }) {
  const isPdf = kind === 'resume'
  const [file, setFile] = useState(null)
  const [preview, setPreview] = useState(null)
  const [reading, setReading] = useState(false)
  const editor = useRef(null)
  const [description, setDescription] = useState('')
  const [consent, setConsent] = useState(false)
  const [result, setResult] = useState(null)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  const [refresh, setRefresh] = useState(0)
  const heading = useRef(null)
  const [changingPlan, setChangingPlan] = useState(false)

  async function openPlan(id) {
    setChangingPlan(true)
    setError('')
    try {
      const { data } = await api.get('/placement/job/' + id + '/plan')
      setResult({ plan: data })
      requestAnimationFrame(() => heading.current?.focus())
    } catch (error) { setError(message(error)) }
    finally { setChangingPlan(false) }
  }

  function choose(next) {
    if (busy || reading || !next) return
    setPreview(null)
    setResult(null)
    setConsent(false)
    if (!next.name.toLowerCase().endsWith('.pdf') || next.type !== 'application/pdf' ||
      next.size > 2 * 1024 * 1024 || !next.size) {
      setFile(null)
      setError('Choose a non-empty PDF file up to 2 MB.')
      return
    }
    setError('')
    setFile(next)
  }

  async function previewText() {
    if (!file || reading || busy) return
    setConsent(false)
    setReading(true)
    setError('')
    const body = new FormData()
    body.append('file',file)
    try {
      const { data } = await api.post('/placement/resume/preview',body)
      setPreview(data)
      requestAnimationFrame(() => editor.current?.focus())
    } catch (error) { setError(message(error)) }
    finally { setReading(false) }
  }

  async function analyse(event) {
    event.preventDefault()
    setBusy(true)
    setError('')
    setResult(null)
    const body = isPdf ? new FormData() : { description: description.trim(), allowGemini: consent }
    if (isPdf) {
      body.append('file', file)
      body.append('allowGemini', String(consent))
      if (consent && preview) {
        const { career, excerpt } = preview
        body.append('review', new Blob([JSON.stringify({career,excerpt})], {type:'application/json'}))
      }
      setConsent(false)
    }
    try {
      const { data } = await api.post('/placement/' + kind, body, { timeout: 30000 })
      setResult({ ...data, requested: consent })
      setPreview(null)
      setRefresh(value => value + 1)
      setConsent(false)
      requestAnimationFrame(() => heading.current?.focus())
    } catch (error) { setError(message(error)) }
    finally { setBusy(false) }
  }

  const disabled = busy || reading || changingPlan || (isPdf ? !file || (consent && !preview?.excerpt.trim()) : description.trim().length < 20)
  return (
    <div className="placement pl-layout">
      <div className="grid gap-5 min-w-0">
        <form className="panel" onSubmit={analyse}>
          <h3>{isPdf ? <FileText size={20} /> : <BriefcaseBusiness size={20} />}
            {isPdf ? 'Review your résumé' : 'Compare a job posting'}</h3>
          <p>{isPdf ? 'Check your résumé against the skills for ' + plan.selected + '.'
            : 'Paste a public posting to compare its requirements with your profile.'}</p>
          {isPdf ? (
            <label className="pl-file" onDrop={event => {
              event.preventDefault()
              choose(event.dataTransfer.files[0])
            }} onDragOver={event => event.preventDefault()}>
              <input className="sr-only" type="file" disabled={busy || reading} accept=".pdf,application/pdf"
                onChange={event => { choose(event.target.files[0]); event.target.value = '' }} />
              <CloudUpload size={34} />
              <strong>{file ? file.name : 'Choose a PDF or drop it here'}</strong>
              <small>{file ? 'Choose another file' : 'Selectable text · 2 MB · up to 5 pages'}</small>
            </label>
          ) : (
            <label className="field mt-4">
              Job description
              <textarea rows={8} value={description} required minLength={20} maxLength={12000}
                placeholder="Paste the role, skills, qualifications and responsibilities…"
                disabled={busy || changingPlan} onChange={event => {
                  setDescription(event.target.value); setConsent(false); setResult(null)
                }} />
              <small>{description.length.toLocaleString('en-IN')} / 12,000 characters · minimum 20</small>
            </label>
          )}
          {!isPdf && !description && <button type="button" className="text-link mt-2" disabled={busy || changingPlan}
            onClick={() => { setDescription(samplePosting); setConsent(false); setResult(null); setError('') }}>
            Try a sample posting
          </button>}
          {isPdf && preview && <div className="mt-5">
            <label className="field">Text for Gemini
              <textarea ref={editor} value={preview.excerpt} rows={7} maxLength={6000} disabled={busy}
                spellCheck={false} autoComplete="off" aria-describedby="excerpt-help"
                onChange={event => {setPreview({...preview,excerpt:event.target.value}); setConsent(false)}}/>
            </label>
            <small id="excerpt-help">
              {preview.excerpt.length.toLocaleString('en-IN')} / 6,000 characters · {preview.truncated && 'Preview shortened. '}
              Automatic masking may miss identifiers. Remove private details and keep factual statements only.
              The skills comparison still uses your original PDF.
            </small>
            <button type="button" className="text-link mt-2" disabled={busy}
              onClick={()=>{setConsent(false); setPreview(null); setError('')}}>Discard preview</button>
          </div>}
          <div className="pl-consent">
            <p><LockKeyhole size={15} /> Private comparison by default</p>
            {isPdf && !preview ? <>
              <small>Analyse the PDF on this server. To request optional Gemini feedback, review the text first.</small>
              {file && <button className="btn alt mt-3" type="button" disabled={busy || reading} onClick={previewText}>
                <FileText size={16}/>{reading ? 'Reading PDF…' : 'Preview text for Gemini'}
              </button>}
            </> : <label>
              <input type="checkbox" checked={consent} disabled={busy || (isPdf && !preview.excerpt.trim())}
                onChange={event => setConsent(event.target.checked)} />
              <span>{isPdf
                ? 'I agree to send only the reviewed text above and my target role (' + preview.career + ') to Google Gemini for this review. The excerpt may still contain personal details.'
                : 'Send this posting and detected skill gaps to Google Gemini for extra preparation advice.'} <b>Optional</b></span>
            </label>}
          </div>
          {error && <div role="alert" className="error mb-3">{error}</div>}
          <button className="btn" disabled={disabled}>
            {busy ? <><LoaderCircle className="motion-safe:animate-spin" size={17} /> Analysing…</> :
              <>{isPdf ? 'Analyse résumé' : 'Analyse job description'} <ArrowRight size={17} /></>}
          </button>
        </form>
        {result &&
          <section className="panel">
            <h3 ref={heading} tabIndex={-1}><Check size={19} /> {result.comparison ? 'Comparison results' : 'Saved preparation plan'}</h3>
            {!isPdf && result.plan?.tasks.length > 0 && <JobChecklist key={result.plan.id}
              plan={result.plan} disabled={changingPlan} onBusy={setChangingPlan}
              onSave={updated => setResult(current => current?.plan?.id === updated.id ? { ...current, plan: updated } : current)} />}
            {result.comparison && <>
              <p>Rule-based analysis checks keywords and headings. Verify all matches against the original.</p>
              {isPdf ? <ResumeFindings comparison={result.comparison} /> :
                <JobFindings comparison={result.comparison} />}
              <ModelNote result={result} requested={result.requested} />
              {isPdf && <div className="mt-5">
                <h4>Practise a résumé question</h4>
                {result.practiceLines?.length ? <>
                  <p>Choose one original line. Check for private details and edit it before starting the interview.
                    Your permission for résumé feedback ends here.</p>
                  {result.practiceLines.map(line=><div key={line} className="pl-edit">
                    <p>{line}</p>
                    <button className="text-link mt-2" type="button" onClick={()=>go('interview',{bullet:line})}>
                      Practise this line <ArrowRight size={15}/>
                    </button>
                  </div>)}
                </> : <>
                  <p>We couldn’t pick a clear action line from the document. Enter one example of your work in the interview form.</p>
                  <button className="text-link mt-2" type="button" onClick={()=>go('interview',{bullet:''})}>
                    Enter my own line <ArrowRight size={15}/>
                  </button>
                </>}
              </div>}
            </>}
          </section>}
      </div>
      <SummaryHistory key={refresh} kind={kind} openPlan={openPlan} disabled={busy || changingPlan}
        onRemove={id => setResult(current => current?.plan?.id === id ? null : current)} />
    </div>
  )
}

export const Resume = props => <Analyser kind="resume" {...props} />
export const Jobs = props => <Analyser kind="job" {...props} />

function ProjectCard({ item, saved, toggle, saving, past, practise, highlighted }) {
  const [advice, setAdvice] = useState(null)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')

  async function requestAdvice() {
    setLoading(true)
    setError('')
    try {
      const { data } = await api.post('/placement/projects/' + item.id + '/advice')
      setAdvice(data)
    } catch (error) { setError(message(error)) }
    finally { setLoading(false) }
  }

  return (
    <article className={'panel pl-project' + (highlighted ? ' pl-suggested' : '')}>
      <div className="flex justify-between gap-2 items-center">
        <span className="pl-level">{item.difficulty}</span>
        <button className="pl-save" aria-pressed={saved} onClick={() => toggle(item.id, !saved)} disabled={saving}>
          {saved ? <BookmarkCheck size={18} /> : <Bookmark size={18} />} {saved ? 'Saved' : 'Save'}
        </button>
      </div>
      <h3>{item.title}</h3>
      <small>{item.career} · {item.id.startsWith('gemini-') ? 'Gemini proposal' : 'Rule-based idea'}</small>
      <p className="my-3">{item.problem}</p>
      <Chips items={item.stack} />
      {saved && practise && <button type="button" className="btn alt mt-4" onClick={() => practise(item)}>
        Practise interview <ArrowRight size={16} />
      </button>}
      <details>
        <summary>Project brief <ChevronDown size={17} /></summary>
        <p>{item.focus}</p>
        <h4>Features</h4>
        <Lines items={item.features} />
        <h4>Data storage</h4><p>{item.database}</p>
        <h4>Milestones</h4>
        <Lines items={item.milestones} ordered />
        {!past && !advice && <button className="btn alt mt-4" onClick={requestAdvice} disabled={loading}>
          <Sparkles size={16} />{loading ? 'Checking…' : 'Ask Gemini for tips'}</button>}
        {error && <p className="error" role="alert">{error}</p>}
        {advice && <ModelNote result={advice} requested />}
      </details>
    </article>
  )
}

export function Projects({ plan, go }) {
  const [data, setData] = useState(null)
  const [savedOnly, setSavedOnly] = useState(false)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')
  const [retry, setRetry] = useState(0)
  const [difficulty, setDifficulty] = useState('Intermediate')
  const [consent, setConsent] = useState(false)
  const [generating, setGenerating] = useState(false)
  const [notice, setNotice] = useState('')
  const [highlight, setHighlight] = useState('')
  useEffect(() => {
    const abort = new AbortController()
    api.get('/placement/projects', { signal: abort.signal })
      .then(({ data }) => { setData(data); setError('') })
      .catch(error => { if (!abort.signal.aborted) setError(message(error)) })
    return () => abort.abort()
  }, [plan.selected, retry])

  function view(saved) {
    setSavedOnly(saved)
    setConsent(false)
    setHighlight('')
    setNotice('')
  }

  async function generate(event) {
    event.preventDefault()
    if (!consent || generating) return
    setGenerating(true)
    setNotice('')
    setError('')
    setHighlight('')
    try {
      const { data: result } = await api.post('/placement/projects/generate', { difficulty, allowGemini: true })
      setHighlight(result.project.id)
      if (result.saved) {
        setData(previous => ({ ...previous, saved: [result.project, ...previous.saved] }))
        setSavedOnly(true)
        setNotice('Saved a new Gemini proposal. Check the details before building it.')
      } else {
        setNotice('Gemini could not provide a valid proposal. Try the highlighted rule-based idea, ' + result.project.title + '. No new project was saved.')
      }
    } catch (error) { setError(message(error)) }
    finally { setGenerating(false); setConsent(false) }
  }

  function practise(item) {
    go('interview', { project: item.title + ' — ' + item.problem })
  }

  async function toggle(id, saved) {
    if (!saved && id.startsWith('gemini-') && !window.confirm('Remove this generated project? It cannot be restored.')) return
    setHighlight('')
    setNotice('')
    setSaving(true)
    setError('')
    try {
      const response = await api.put('/placement/projects/' + id, { saved })
      setData(value => ({ ...value, saved: response.data }))
    } catch (error) { setError(message(error)) }
    finally { setSaving(false) }
  }

  return (
    <div className="placement">
      <div className="pl-head">
        <div><h3><Layers size={20} /> {plan.selected}</h3>
          <p>These are proposals. Only describe work you actually completed in an interview.</p></div>
        {data && <button className="btn alt" aria-pressed={savedOnly} disabled={generating} onClick={() => view(!savedOnly)}>
          <Bookmark size={17} /> {savedOnly ? 'Show suggestions' : 'Saved projects (' + data.saved.length + ')'}
        </button>}
      </div>
      {data && !savedOnly && <details className="panel pl-generate">
        <summary><span className="flex items-center gap-2"><Sparkles size={18}/> Generate another idea with Gemini</span><ChevronDown size={17}/></summary>
        <form onSubmit={generate}>
          <label className="field">Difficulty
            <select value={difficulty} disabled={generating} onChange={e => { setDifficulty(e.target.value);setConsent(false) }}>
              {['Beginner','Intermediate','Advanced'].map(level => <option key={level}>{level}</option>)}
            </select>
          </label>
          <div className="pl-consent">
            <label><input type="checkbox" checked={consent} disabled={generating} onChange={e => setConsent(e.target.checked)}/>
              <span>Allow Google Gemini to use my role, skill levels, interests and study time for this proposal.
                A valid proposal will be saved. Without a configured key, the app suggests a local idea.</span>
            </label>
          </div>
          <button className="btn" disabled={generating || saving || !consent}>
            {generating ? 'Generating…' : 'Generate and save'}
          </button>
        </form>
      </details>}
      {notice && <p className="notice mb-4" role="status">{notice}</p>}
      {error && <p className="error" role="alert">{error} {!data && <button onClick={() => setRetry(retry + 1)}>Retry</button>}</p>}
      {!data && !error && <p role="status">Finding projects…</p>}
      {data && <div className="pl-projects">
        {(savedOnly ? data.saved : data.ideas).map(item =>
          <ProjectCard key={item.id} item={item} saved={data.saved.some(brief => brief.id === item.id)}
            past={savedOnly} toggle={toggle} saving={saving || generating} highlighted={highlight === item.id}
            practise={item.career === plan.selected ? practise : null} />)}
      </div>}
      {savedOnly && !data?.saved.length && <p className="panel">Use Save on a suggestion to keep your first project here.</p>}
    </div>
  )
}
