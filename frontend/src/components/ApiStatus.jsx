import { useEffect, useState } from 'react'
import { RefreshCw } from 'lucide-react'
import { checkHealth } from '../api/health'

const labels = {
  pending: 'Checking API…',
  up: 'API connected',
  down: 'API unavailable',
}

export default function ApiStatus() {
  const [state, setState] = useState('pending')
  const [attempt, setAttempt] = useState(0)

  useEffect(() => {
    const controller = new AbortController()
    const { signal } = controller
    checkHealth(signal)
      .then(() => { if (!signal.aborted) setState('up') })
      .catch(() => { if (!signal.aborted) setState('down') })
    return () => controller.abort()
  }, [attempt])

  function retry() {
    setState('pending')
    setAttempt(n => n + 1)
  }

  return (
    <div className="flex items-center gap-2 text-sm font-semibold">
      <span className={'dot ' + state} />
      <span role="status">{labels[state]}</span>
      <button type="button" className="refresh" onClick={retry}
        disabled={state === 'pending'} aria-label="Check API again">
        <RefreshCw size={15} className={state === 'pending' ? 'motion-safe:animate-spin' : ''} />
        {state === 'down' && 'Retry'}
      </button>
    </div>
  )
}
