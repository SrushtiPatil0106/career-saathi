import { useRef, useState } from 'react'
import {
  ArrowRight, ArrowUp, ArrowUpRight, Bot, BrainCircuit, ChartNoAxesColumn,
  Cloud, CodeXml, Coffee, Database, Layers, Smartphone, Workflow, X,
} from 'lucide-react'

// Editorial examples for the public landing page. Matching will use the backend catalogue.
const paths = [
  {
    title: 'Java Backend Developer', icon: Coffee, tone: 'orange',
    summary: 'Build APIs and the services behind web apps.',
    skills: 'Java, SQL, Spring Boot',
    idea: 'Write a library API that checks whether a book is available before lending it out.',
  },
  {
    title: 'Frontend Developer', icon: CodeXml, tone: 'blue',
    summary: 'Create accessible, interactive web experiences.',
    skills: 'HTML, CSS, JavaScript, React',
    idea: 'Build a responsive timetable that students can filter by branch using only a keyboard.',
  },
  {
    title: 'AI/ML Engineer', icon: BrainCircuit, tone: 'purple',
    summary: 'Train and evaluate models that learn from data.',
    skills: 'Statistics, linear algebra, model evaluation',
    idea: 'Train a classifier on public flower measurements. Test it on examples it has never seen.',
  },
  {
    title: 'Data Analyst', icon: ChartNoAxesColumn, tone: 'green',
    summary: 'Turn raw data into useful insights and charts.',
    skills: 'Spreadsheets, SQL, data visualisation',
    idea: 'Chart monthly rainfall from a public dataset. Explain the effect of one missing month.',
  },
  {
    title: 'Full Stack Developer', icon: Layers, tone: 'purple',
    summary: 'Connect a user interface to APIs and databases.',
    skills: 'JavaScript, React, REST, SQL',
    idea: 'Build a campus club directory with a form, an API and a database. Prevent duplicate clubs.',
  },
  {
    title: 'Generative AI Developer', icon: Bot, tone: 'blue',
    summary: 'Design and test tools that use generative models.',
    skills: 'Java, Spring AI, prompt design, evaluation',
    idea: 'Answer questions about a public course syllabus with citations. Test a question the syllabus cannot answer.',
  },
  {
    title: 'Data Scientist', icon: Database, tone: 'green',
    summary: 'Use experiments and statistics to test ideas.',
    skills: 'Probability, SQL, experimental design',
    idea: 'Compare two hypothetical canteen queue systems using simulated arrivals. Report uncertainty in the wait times.',
  },
  {
    title: 'Cloud Engineer', icon: Cloud, tone: 'orange',
    summary: 'Run secure, dependable applications in the cloud.',
    skills: 'Linux, networking, identity and access',
    idea: 'Sketch how to host a college events website. Decide which services need public access and estimate the cost.',
  },
  {
    title: 'DevOps Engineer', icon: Workflow, tone: 'blue',
    summary: 'Automate builds, deployments and monitoring.',
    skills: 'Git, Linux, Docker, continuous integration',
    idea: 'Create a workflow that builds a small Java app and stops when a unit test fails.',
  },
  {
    title: 'Android Developer', icon: Smartphone, tone: 'green',
    summary: 'Build mobile apps for Android devices.',
    skills: 'Kotlin, Android SDK, Jetpack Compose',
    idea: 'Create an offline study timer that keeps the remaining time when the screen rotates.',
  },
]

export default function CareerPaths() {
  const [expanded, setExpanded] = useState(false)
  const [selected, setSelected] = useState(null)
  const dialog = useRef(null)

  function openPath(path) {
    setSelected(path)
    dialog.current.showModal()
  }

  return (
    <section id="careers" className="band">
      <div className="wrap">
        <div className="section-heading">
          <h2>Explore career paths</h2>
          <button className="text-link" aria-expanded={expanded} aria-controls="path-list"
            onClick={() => setExpanded(!expanded)}>
            {expanded ? <>Show fewer <ArrowUp size={18} /></> :
              <>View all {paths.length} paths <ArrowRight size={18} /></>}
          </button>
        </div>
        <div id="path-list" className="grid gap-5 sm:grid-cols-2 lg:grid-cols-4">
          {(expanded ? paths : paths.slice(0, 4)).map(path => (
            <button className="path" key={path.title} onClick={() => openPath(path)}
              aria-haspopup="dialog">
              <span className={'icon-box ' + path.tone}><path.icon size={26} /></span>
              <ArrowUpRight className="diagonal" size={20} />
              <strong>{path.title}</strong>
              <span className="secondary">{path.summary}</span>
            </button>
          ))}
        </div>
      </div>
      <dialog ref={dialog} aria-labelledby="role-title" onClose={() => setSelected(null)}>
        <button className="icon-button absolute right-4 top-4" aria-label="Close career details"
          onClick={() => dialog.current.close()}><X size={21} /></button>
        {selected && <>
          <span className={'icon-box ' + selected.tone}><selected.icon size={28} /></span>
          <h2 id="role-title">{selected.title}</h2>
          <p>{selected.summary}</p>
          <h3>Skills to explore</h3>
          <p>{selected.skills}</p>
          <h3>Try a mini project</h3>
          <p>{selected.idea}</p>
        </>}
      </dialog>
    </section>
  )
}
