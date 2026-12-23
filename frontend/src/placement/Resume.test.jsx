import { it, expect, vi } from 'vitest'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { Resume } from './index'
import api from '../api/client'

vi.mock('../api/client', () => ({default: {get:vi.fn(),post:vi.fn()}}))

const role = 'Java Backend Developer'
const preview = {career:role,excerpt:'Built a Java timetable. [email]',truncated:false}
const report = {source:'RULE_BASED',comparison:{found:['Java'],gaps:[],suggestions:['Check claims.'],revisions:[]}}
const file = name => new File(['%PDF-placeholder'],name,{type:'application/pdf'})

it('blocks sending an unreviewed PDF and clears consent after edits or replacement', async () => {
  const user = userEvent.setup()
  api.get.mockResolvedValue({data:[]})
  api.post.mockResolvedValueOnce({data:preview}).mockResolvedValueOnce({data:report})
  const {container} = render(<Resume plan={{selected:role}}/>)
  const input = container.querySelector('input[type=file]')
  await user.upload(input,file('one.pdf'))
  expect(screen.queryByRole('checkbox')).toBeNull()
  await user.click(screen.getByRole('button',{name:'Preview text for Gemini'}))
  const editor = await screen.findByRole('textbox',{name:'Text for Gemini'})
  expect(editor.value).toBe(preview.excerpt)
  const consent = screen.getByRole('checkbox')
  expect(consent).not.toBeChecked()
  await user.click(consent)
  await user.clear(editor)
  expect(consent).not.toBeChecked()
  expect(consent).toBeDisabled()
  await user.type(editor,'Java')
  await user.click(consent)
  await user.upload(input,file('other.pdf'))
  expect(screen.queryByRole('checkbox')).toBeNull()
  expect(screen.queryByRole('textbox')).toBeNull()
  await user.click(screen.getByRole('button',{name:'Analyse résumé'}))
  expect(await screen.findByText('Comparison results')).toBeVisible()
  const [path, body] = api.post.mock.calls.at(-1)
  expect(path).toBe('/placement/resume')
  expect(body.get('allowGemini')).toBe('false')
  expect(body.has('review')).toBe(false)
  expect(body.get('file').name).toBe('other.pdf')
})

it('sends only the approved revision as the review part',async () => {
  const user = userEvent.setup()
  api.get.mockResolvedValue({data:[]})
  api.post.mockResolvedValueOnce({data:preview}).mockResolvedValueOnce({data:report})
  const {container} = render(<Resume plan={{selected:role}}/>)
  await user.upload(container.querySelector('input[type=file]'),file('one.pdf'))
  await user.click(screen.getByRole('button',{name:'Preview text for Gemini'}))
  const editor = await screen.findByRole('textbox',{name:'Text for Gemini'})
  await user.clear(editor)
  await user.type(editor,'Java')
  await user.click(screen.getByRole('checkbox'))
  await user.click(screen.getByRole('button',{name:'Analyse résumé'}))
  expect(await screen.findByText('Comparison results')).toBeVisible()
  const [, body] = api.post.mock.calls.at(-1)
  expect(body.get('allowGemini')).toBe('true')
  const part = body.get('review')
  expect(part.type).toBe('application/json')
  const text = await new Promise((resolve,reject) => {
    const reader = new FileReader()
    reader.onload = () => resolve(reader.result)
    reader.onerror = () => reject(reader.error)
    reader.readAsText(part)
  })
  expect(JSON.parse(text)).toEqual({career:role,excerpt:'Java'})
  expect(screen.queryByRole('textbox')).toBeNull()
})

it('offers the original line in memory without starting an interview or passing review consent',async () => {
  const user = userEvent.setup()
  const go = vi.fn()
  const bullet = 'I worked on a Java library application.'
  api.get.mockResolvedValue({data:[]})
  api.post.mockResolvedValueOnce({data:{...report,practiceLines:[bullet]}})
  const {container} = render(<Resume plan={{selected:role}} go={go}/>)
  await user.upload(container.querySelector('input[type=file]'),file('cv.pdf'))
  await user.click(screen.getByRole('button',{name:'Analyse résumé'}))
  await user.click(await screen.findByRole('button',{name:'Practise this line'}))
  expect(go).toHaveBeenCalledWith('interview',{bullet})
  expect(api.post.mock.calls.at(-1)[0]).toEqual('/placement/resume')
})
