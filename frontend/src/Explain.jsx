import { useState } from 'react'
import { Sparkles } from 'lucide-react'
import api from './api/client'

export default function Explain({plan}) {
  const [result,setResult]=useState(null)
  const [busy,setBusy]=useState(false)
  const [error,setError]=useState('')
  async function explain(){
    setError('')
    setBusy(true)
    try { setResult((await api.post('/explain')).data) }
    catch(e){ setError(e.message) }
    finally {setBusy(false)}
  }
  return <div className="notice">
    {result ? <><strong>{result.source}</strong>
      <p className="whitespace-pre-line mt-2">{result.answer}</p></> :
      <div className="flex flex-wrap gap-3 items-center justify-between">
        <div className="grow basis-56"><b>What sets these three roles apart?</b>
          <p>Compare your skill breakdowns with Gemini if configured, or with local rules.</p></div>
        <button onClick={explain} className="btn alt" disabled={busy || !plan?.profile}>
          <Sparkles size={17}/>{busy?'Comparing…':'Explain my options'}</button>
      </div>}
    {error && <div className="error">{error}</div>}
  </div>
}
