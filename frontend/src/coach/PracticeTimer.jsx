import { useEffect, useState } from 'react'
import { Pause, Play, RotateCcw, Timer } from 'lucide-react'

const LIMIT = 90_000
const display = ms => {
  const total = Math.ceil(ms/1000)
  return Math.floor(total/60) + ':' + String(total%60).padStart(2,'0')
}

// The clock is a speaking aid, not part of the rubric. Background tabs may pause
// interval callbacks, so always recompute the time from the monotonic deadline.
export default function PracticeTimer() {
  const [remaining, setRemaining] = useState(LIMIT)
  const [deadline, setDeadline] = useState(null)
  const running = deadline !== null
  useEffect(() => {
    if (deadline === null) return
    const tick = setInterval(() => {
      const left = Math.max(0,deadline - performance.now())
      setRemaining(left)
      if (left === 0) setDeadline(null)
    }, 200)
    return () => clearInterval(tick)
  },[deadline])
  function toggle() {
    if (running) {
      setRemaining(Math.max(0,deadline-performance.now()))
      setDeadline(null)
    } else {
      if (!remaining) setRemaining(LIMIT)
      setDeadline(performance.now() + (remaining || LIMIT))
    }
  }
  return <div className="coach-clock">
    <Timer size={17} aria-hidden="true"/>
    <span role="timer" aria-label="Practice time remaining">{display(remaining)}</span>
    <button type="button" className="text-link" onClick={toggle}>
      {running ? <Pause size={14}/> : <Play size={14}/>}
      {running ? 'Pause' : !remaining ? 'Start again' : remaining===LIMIT ? 'Start timer' : 'Resume timer'}
    </button>
    {(running || remaining!==LIMIT) && <button type="button" className="text-link"
      onClick={()=>{setDeadline(null);setRemaining(LIMIT)}}>
      <RotateCcw size={14}/> Reset
    </button>}
    <span role="status">{!remaining ? 'Time’s up. Keep writing or submit when ready.' : 'Optional · No automatic submission'}</span>
  </div>
}
