import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { it, expect, vi } from 'vitest'
import api from '../api/client'
import { Mentor } from './index'

vi.mock('../api/client', () => ({default:{get:vi.fn(),post:vi.fn()}}))

it('shows the local-only mode when no key was configured', async () => {
  api.get.mockResolvedValueOnce({data:[]}).mockResolvedValueOnce({data:{geminiConfigured:false,readings:46}})
  render(<Mentor plan={{selected:'Java Backend Developer'}}/>)
  expect(await screen.findByText(/Local guidance is active/)).toBeVisible()
  expect(screen.queryByRole('checkbox')).toBeNull()
})

it('asks permission per message and reports the search and function actually used', async () => {
  const user = userEvent.setup()
  api.get.mockResolvedValueOnce({data:[]}).mockResolvedValueOnce({data:{geminiConfigured:true,neuralSearch:true,readings:46}})
  api.post.mockResolvedValueOnce({data:{id:'1',question:'Study?',source:'GEMINI',answer:'Practise joins.',
    retrieval:'GEMINI_EMBEDDING',tool:'studySchedule',sentAt:'2026-02-01T12:00:00Z',sources:[]}})
  render(<Mentor plan={{selected:'Java Backend Developer'}}/>)
  const consent = await screen.findByRole('checkbox', {name:/Allow Google/})
  expect(consent).not.toBeChecked()
  await user.click(consent)
  await user.type(screen.getByRole('textbox'),'Study?')
  await user.click(screen.getByRole('button',{name:'Send'}))
  expect(await screen.findByText(/Gemini semantic search.*Study schedule/)).toBeVisible()
  expect(api.post).toHaveBeenCalledWith('/coach/chat',{question:'Study?',consent:true},expect.anything())
  expect(consent).not.toBeChecked()
})
