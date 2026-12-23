import { useState } from 'react'
import {
  ArrowRight, Bot, BrainCircuit, ChartNoAxesColumn, Check, ChevronDown,
  CircleCheck, CircleDashed, CirclePlus, Cloud, CodeXml, Coffee, Database,
  Hourglass, Layers, ListChecks, Route, Smartphone, Workflow,
} from 'lucide-react'
import { duration, levels, Meter, NoPath, useSave } from './common'
import Explain from '../Explain'

const badges = {
  'Java Backend Developer': [Coffee, 'orange'],
  'Frontend Developer': [CodeXml, 'blue'],
  'Full Stack Developer': [Layers, 'purple'],
  'AI/ML Engineer': [BrainCircuit, 'purple'],
  'Generative AI Developer': [Bot, 'blue'],
  'Data Analyst': [ChartNoAxesColumn, 'green'],
  'Data Scientist': [Database, 'green'],
  'Cloud Engineer': [Cloud, 'orange'],
  'DevOps Engineer': [Workflow, 'blue'],
  'Android Developer': [Smartphone, 'green'],
}

function RoleIcon({ name }) {
  const [Icon, color] = badges[name] || [CodeXml, 'purple']
  return <span className={'icon-box shrink-0 ' + color}><Icon size={23} /></span>
}

function Coverage({ role }) {
  return <div className="pl-stack pl-compact">
    <div className="pl-between">
      <span>Skill coverage</span><strong className="accent">{role.coverage}%</strong>
    </div>
    <Meter label={role.name + ' coverage'} value={role.coverage} />
    <span className="pl-muted">{role.learned.length} of {Object.keys(role.required).length} at target</span>
  </div>
}

function SkillDetails({ role, profile }) {
  return <details className="pl-details">
    <summary>Skill requirements <ChevronDown size={17} /></summary>
    {Object.entries(role.required).map(([skill, value]) =>
      <div className="pl-between pl-mini" key={skill}>
        <span className="inline-flex gap-1 items-center">
          {role.learned.includes(skill)
            ? <CircleCheck size={15} className="pl-success" aria-label="At target" />
            : <CircleDashed size={15} aria-label="Below target" />}{skill}
        </span>
        <span className="pl-muted">{levels[value]}</span>
      </div>)}
    {role.additional.length > 0 && <p>Optional skills include {role.additional.join(', ')}.</p>}
    {role.exercise && <div className="pl-inset mt-3">
      <strong>Try this in Year {profile.year} · {profile.branch}</strong>
      <p>{role.exercise}. {role.practiceTip}</p>
    </div>}
  </details>
}

function RoleCard({ role, rank, current, choose, busy, profile }) {
  const priorities = Object.keys(role.required).filter(skill => !role.learned.includes(skill))
  return <article className={'pl-role pl-stack panel' + (current ? ' pl-current' : '')}>
    <div className="pl-between">
      <RoleIcon name={role.name} />
      {current ? <span className="pl-tag pl-success"><Check size={15} /> Your path</span>
        : rank < 4 ? <span className="pl-tag">Choice {rank}</span> : null}
    </div>
    <div><h3>{role.name}</h3><p>{role.description}</p></div>
    <Coverage role={role} />
    <div className="pl-stack pl-compact">
      <span className="pl-row font-semibold"><Hourglass size={15} className="accent" /> {duration(role.minutes)} estimated
        {role.studyDays > 0 && <> · {role.studyDays} study {role.studyDays === 1 ? 'day' : 'days'}</>}</span>
      <p>{role.reason}</p>
      {priorities.length > 0 && <p><b>Focus areas</b> · {priorities.slice(0, 3).join(', ')}</p>}
    </div>
    <div className="pl-stack pl-foot">
      <SkillDetails role={role} profile={profile} />
      <button type="button" className={'btn' + (current ? '' : ' alt')} disabled={busy}
        onClick={() => choose(role.name)}>
        {current ? 'View skill gaps' : 'Choose this path'} <ArrowRight size={16} />
      </button>
    </div>
  </article>
}

export function Careers({ plan, update, go }) {
  const { save, error, busy } = useSave(update)
  const [showAll, setShowAll] = useState(false)
  const [pending, setPending] = useState('')
  function choose(name) {
    if (name === plan.selected) return go('gaps')
    setPending(name)
    save('/career', { career: name }, () => go('gaps'))
  }
  function card(role, index) {
    return <div className="pl-choice" key={role.name}>
      <RoleCard role={role} profile={plan.profile} rank={index + 1} current={role.name === plan.selected} busy={busy} choose={choose} />
      {pending === role.name && error && <div className="error" role="alert">{error}</div>}
    </div>
  }
  return <div className="pl-root pl-stack">
    <div className="pl-between">
      <div><h2>Your top three paths</h2>
        <p>We rank roles using your profile. Coverage measures required skills at their target level.</p>
      </div>
      <button type="button" onClick={() => go('profile')} className="btn alt">Edit profile</button>
    </div>
    {!plan.profile.preferred.length && !plan.profile.interests.length && !Object.keys(plan.profile.skills).length &&
      <div className="notice">All roles are tied because you haven’t added skills, interests or preferred roles yet.
        These paths are listed alphabetically. Edit your profile for more relevant suggestions.</div>}
    <details className="pl-ranking">
      <summary>How recommendations work <ChevronDown size={17} /></summary>
      <p>Coverage is the number of requirements you meet divided by the number of required skills, rounded to a percentage.
        The ranking starts with that number, adds 50 points for a preferred role and 20 for each shared interest.
        Ties follow alphabetical order. The score does not predict employment.</p>
      <p>The first role is selected when you join. Choose another to change your study plan.
        Each missing proficiency level adds an hour of guided practice. Study days divide this full exercise
        estimate by your daily budget and round up. Open My roadmap for remaining work and dates around exams.
        Your year and goal keywords guide the practice advice. They have no effect on coverage.</p>
    </details>
    <div className="pl-roles">{plan.careers.slice(0, 3).map(card)}</div>
    <Explain plan={plan} />
    <div className="pl-between">
      <p>Switching paths keeps completed work for each role.</p>
      <button className="btn alt" onClick={() => setShowAll(!showAll)} aria-expanded={showAll}>
        {showAll ? 'Hide other paths' : 'Compare all ' + plan.careers.length + ' paths'}
        <ChevronDown size={17} className={showAll ? 'rotate-180' : ''} />
      </button>
    </div>
    {showAll && <div className="pl-roles">{plan.careers.slice(3).map((role, i) => card(role, i + 3))}</div>}
  </div>
}

const groups = [
  ['learning', 'Learning in progress', Hourglass, 'orange', 'No skills are currently below their target level.'],
  ['missing', 'Missing skills', CircleDashed, 'purple', 'Every required skill has a rating.'],
  ['learned', 'Already learned', CircleCheck, 'green', 'Completed skill ratings will appear here.'],
  ['additional', 'Recommended extras', CirclePlus, 'blue', 'No additional skills are listed.'],
]

export function Gaps({ plan, go }) {
  const role = plan.careers.find(c => c.name === plan.selected)
  if (!role) return <NoPath go={go} />
  return <div className="pl-root pl-stack">
    <div className="panel pl-stack">
      <div className="pl-between">
        <div className="pl-row"><RoleIcon name={role.name} /><h2>{role.name}</h2></div>
        <button className="btn alt" onClick={() => go('careers')}>Change role</button>
      </div>
      <Coverage role={role} />
      <p>Levels come from your self-assessment. Revisit them after practice. Optional skills don’t affect coverage.</p>
      <div className="pl-row">
        <button className="btn" onClick={() => go('roadmap')}><Route size={16} /> Open roadmap</button>
        <button className="btn alt" onClick={() => go('profile')}><ListChecks size={16} /> Update skills</button>
      </div>
    </div>
    <div className="pl-columns">
      {groups.map(([key, title, Icon, tone, empty]) =>
        <section key={key} className="panel pl-stack">
          <div className="pl-row">
            <span className={'icon-box ' + tone}><Icon size={19} /></span>
            <h3>{title} ({role[key].length})</h3>
          </div>
          {!role[key].length && <p>{empty}</p>}
          {role[key].map(skill => {
            const actual = plan.profile.skills[skill] || 0
            const goal = role.required[skill]
            return <div key={skill} className="pl-stack pl-compact">
              <div className="pl-between">
                <b>{skill}</b>
                <span className="pl-muted">{levels[actual]}{goal ? ' → ' + levels[goal] : ' · Optional'}</span>
              </div>
              {goal && <Meter label={skill + ' proficiency toward target'} value={Math.min(100, Math.round(100 * actual / goal))} />}
            </div>
          })}
        </section>)}
    </div>
  </div>
}
