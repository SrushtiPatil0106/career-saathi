import { useRef, useState } from 'react'
import {
  ArrowLeft, ArrowRight, Check, CircleCheck, CalendarDays, Plus, X, Search,
} from 'lucide-react'
import { duration, formatDay, indiaToday, levels, plusDays, useSave } from './common'

const steps = [
  ['Education', 'Tell us about yourself', 'Start with your college and programme details. You can change them later.'],
  ['Skills', 'What can you do already?', 'Select skills you have practised. Adjust the level for each one or continue with an empty list.'],
  ['Interests', 'What do you want to work on?', 'Choose topics and roles you’d like to explore. Leave either list blank if you’re unsure.'],
  ['Study time', 'Make room for learning', 'Pick a sustainable daily budget and a date to aim for. Calendar days use Indian Standard Time.'],
]

function emptyProfile() {
  return {
    fullName: '', degree: '', branch: '', year: 1, skills: {}, interests: [], preferred: [],
    dailyMinutes: 60, goals: '', targetDate: plusDays(indiaToday(), 90), exams: [], paused: false,
  }
}

function Education({ profile: p, set }) {
  return <div className="pl-fields">
    <label className="field pl-wide">Full name
      <input required value={p.fullName} maxLength={100} pattern=".*\S.*" autoComplete="name"
        placeholder="Your name" onChange={e => set('fullName', e.target.value)} />
    </label>
    <label className="field">Degree
      <input required list="degrees" placeholder="e.g. B.Tech" value={p.degree} pattern=".*\S.*" maxLength={60}
        onChange={e => set('degree', e.target.value)} />
    </label>
    <datalist id="degrees">{['B.Tech', 'B.E.', 'B.Sc.', 'BCA', 'M.Tech', 'MCA', 'Diploma'].map(d => <option key={d}>{d}</option>)}</datalist>
    <label className="field">Academic year
      <select value={p.year} onChange={e => set('year', Number(e.target.value))}>
        {Array.from({ length: 8 }, (_, i) => <option key={i} value={i + 1}>Year {i + 1}</option>)}
      </select>
    </label>
    <label className="field pl-wide">Branch or major
      <input required value={p.branch} placeholder="e.g. Computer Engineering" pattern=".*\S.*" maxLength={100}
        onChange={e => set('branch', e.target.value)} />
    </label>
  </div>
}

function Picks({ options, selected, onPick }) {
  return <div className="pl-row">
    {options.map(item => <button key={item} type="button" className="pl-chip"
      aria-pressed={selected.includes(item)} onClick={() => onPick(item)}>
      {selected.includes(item) && <Check size={14} />}{item}
    </button>)}
  </div>
}

function Skills({ plan, profile, set }) {
  const [query, setQuery] = useState('')
  const keys = Object.keys(profile.skills)
  function toggle(name) {
    const updated = { ...profile.skills }
    if (updated[name]) delete updated[name]
    else updated[name] = 1
    set('skills', updated)
  }
  const options = plan.skills.filter(skill => skill.toLowerCase().includes(query.trim().toLowerCase()))
  return <div className="pl-stack">
    <label className="pl-search"><Search size={18} />
      <input type="search" placeholder="Search skills" aria-label="Search skills"
        value={query} onChange={e => setQuery(e.target.value)} />
    </label>
    <div className="pl-picklist">
      {options.length ? <Picks options={options} selected={keys} onPick={toggle} /> :
        <p>No matching skill. Try another term.</p>}
    </div>
    <div className="pl-between"><strong>Proficiency levels</strong><span className="pl-muted" role="status">{keys.length} selected</span></div>
    {keys.length > 0 ? <div>
      {keys.map(skill => <div key={skill} className="pl-level">
        <span>{skill}</span>
        <select aria-label={skill + ' proficiency'} value={profile.skills[skill]}
          onChange={e => set('skills', { ...profile.skills, [skill]: Number(e.target.value) })}>
          {levels.slice(1).map((level, index) => <option key={level} value={index + 1}>{level}</option>)}
        </select>
        <button type="button" aria-label={'Remove ' + skill} onClick={() => toggle(skill)}><X size={17} /></button>
      </div>)}
    </div> : <p>Select a skill above to rate it.</p>}
  </div>
}

function Interests({ profile, set, plan }) {
  function toggle(key, item) {
    const current = profile[key]
    set(key, current.includes(item) ? current.filter(x => x !== item) : [...current, item])
  }
  return <div className="pl-stack">
    <strong>Interests</strong>
    <Picks options={[...new Set(plan.careers.flatMap(c => c.interests))]}
      selected={profile.interests} onPick={value => toggle('interests', value)} />
    <strong>Preferred roles</strong>
    <Picks options={plan.careers.map(c => c.name)} selected={profile.preferred} onPick={value => toggle('preferred', value)} />
    <label className="field">Career goals (optional)
      <textarea rows={2} maxLength={500} placeholder="e.g. Prepare for my first backend internship"
        value={profile.goals} onChange={e => set('goals', e.target.value)} />
    </label>
  </div>
}

function Schedule({ profile, set, onboarding }) {
  const [exam, setExam] = useState('')
  const today = indiaToday()
  const validExam = exam && exam >= today && !profile.exams.includes(exam)
  function addExam() {
    if (!validExam) return
    set('exams', [...profile.exams, exam].sort())
    setExam('')
  }
  return <div className="pl-stack">
    <div className="pl-fields">
      <label className="field">Daily study time
        <select value={profile.dailyMinutes} onChange={e => set('dailyMinutes', Number(e.target.value))}>
          {[...new Set([...Array.from({ length: 48 }, (_, i) => (i + 1) * 15), profile.dailyMinutes])]
            .sort((a, b) => a - b).map(n => <option key={n} value={n}>{duration(n)}</option>)}
        </select>
      </label>
      <label className="field">Target date
        <input type="date" required min={onboarding ? plusDays(today, 1) : undefined} value={profile.targetDate}
          onChange={e => set('targetDate', e.target.value)} />
      </label>
    </div>
    <div className="pl-inset">
      <strong className="pl-row"><CalendarDays size={17} /> Exam dates (optional)</strong>
      <p>We’ll skip these days when scheduling tasks.</p>
      <div className="pl-row">
        <label className="field grow"><input type="date" min={today} aria-label="Exam date"
          value={exam} onChange={e => setExam(e.target.value)} /></label>
        <button type="button" className="btn alt" disabled={!validExam} onClick={addExam}>
          <Plus size={16} /> Add date
        </button>
      </div>
      {exam && profile.exams.includes(exam) && <p role="status">You’ve added this day.</p>}
      {profile.exams.length > 0 && <div className="pl-row">
        {profile.exams.map(d => <button type="button" key={d} className="pl-chip" aria-label={'Remove exam on ' + formatDay(d)}
          onClick={() => set('exams', profile.exams.filter(x => x !== d))}>
          {formatDay(d)} <X size={15} />
        </button>)}
      </div>}
    </div>
    {!onboarding && <label className="pl-row pl-pause">
      <input type="checkbox" checked={profile.paused} onChange={e => set('paused', e.target.checked)} />
      Pause my study schedule
    </label>}
  </div>
}

const forms = [Education, Skills, Interests, Schedule]

function Editor({ plan, update, go, onboarding = false }) {
  const [step, setStep] = useState(0)
  const [profile, setProfile] = useState(() => plan.profile || emptyProfile())
  const [saved, setSaved] = useState(false)
  const { save, busy, error, setError } = useSave(update)
  const title = useRef(null)
  const Component = forms[step]
  const last = step === steps.length - 1

  function set(key, value) {
    setProfile(current => ({ ...current, [key]: value }))
    setSaved(false)
    setError('')
  }

  function move(index) {
    setStep(index)
    setSaved(false)
    setError('')
    requestAnimationFrame(() => title.current?.focus())
  }

  function submit(e) {
    e.preventDefault()
    if (onboarding && !last) return move(step + 1)
    const data = { ...profile }
    for (const field of ['fullName', 'degree', 'branch', 'goals']) data[field] = data[field].trim()
    save('/profile', data, response => {
      if (onboarding) go('careers')
      else {
        setProfile(response.profile)
        setSaved(true)
      }
    })
  }

  return <div className={'pl-root pl-editor' + (onboarding ? ' pl-onboard' : '')}>
    <div className="panel">
      <form onSubmit={submit}>
        <fieldset disabled={busy} className="pl-stack">
          {onboarding ? <div aria-label="Onboarding progress" className="pl-stack">
            <div className="pl-between"><strong className="accent">Step {step + 1} of {steps.length}</strong>
              <span className="pl-muted">{steps[step][0]}</span>
            </div>
            <div className="pl-steps">{steps.map(([name], i) => <span key={name} className={step >= i ? 'active' : ''} />)}</div>
          </div> : <div className="pl-row" aria-label="Profile section">
            {steps.map(([name], i) => <button key={name} className="pl-chip" type="button"
              aria-pressed={step === i} onClick={() => move(i)}>{name}</button>)}
          </div>}
          <div>
            {onboarding ? <h1 className="pl-title" ref={title} tabIndex={-1}>{steps[step][1]}</h1> :
              <h2 ref={title} tabIndex={-1}>{steps[step][0]}</h2>}
            <p>{steps[step][2]}</p>
          </div>
          <Component plan={plan} profile={profile} set={set} onboarding={onboarding} />
          {error && <div role="alert" className="error">{error}</div>}
          {saved && <div role="status" className="pl-row pl-success"><CircleCheck size={18} /> Changes saved.</div>}
          <div className="pl-between pl-divider">
            {onboarding && step > 0 && <button type="button" className="btn alt" onClick={() => move(step - 1)}>
              <ArrowLeft size={16} /> Back
            </button>}
            <button className="btn ml-auto" type="submit">
              {busy ? 'Saving…' : !onboarding ? 'Save changes' : last ? 'See recommendations' : 'Continue'}
              {!busy && (onboarding ? <ArrowRight size={16} /> : <Check size={16} />)}
            </button>
          </div>
        </fieldset>
      </form>
    </div>
  </div>
}

export const Onboarding = props => <Editor {...props} onboarding />
export const Profile = props => <Editor {...props} />
