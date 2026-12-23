import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { it, expect, vi } from 'vitest'
import api from '../api/client'
import { Mentor } from './index'

vi.mock('../api/client', () => ({default:{get:vi.fn(),post:vi.fn(),delete:vi.fn()}}))

it('shows the local-only mode when no key was configured', async () => {
  api.get.mockResolvedValueOnce({data:[]}).mockResolvedValueOnce({data:{geminiConfigured:false,readings:46}}).mockResolvedValueOnce({data:[]})
  render(<Mentor plan={{selected:'Java Backend Developer'}}/>)
  expect(await screen.findByText(/Local guidance is active/)).toBeVisible()
  expect(screen.queryByRole('checkbox')).toBeNull()
})

it('asks permission per message and reports the search and function actually used', async () => {
  const user = userEvent.setup()
  api.get.mockResolvedValueOnce({data:[]}).mockResolvedValueOnce({data:{geminiConfigured:true,neuralSearch:true,readings:46}}).mockResolvedValueOnce({data:[]})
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

it('isolates drafts, permissions and messages when creating and deleting a conversation', async () => {
  const user = userEvent.setup()
  const path = '/coach/chat/sessions'
  const original = {id:'g',question:'General question',answer:'General answer',sources:[],sentAt:'2026-05-05'}
  api.get.mockImplementation(async url=>({data:url==='/ai/status'?{geminiConfigured:true}:
    url==='/coach/chat'?[original]:[]}))
  api.post.mockResolvedValueOnce({data:{id:'x',title:'SQL'}})
    .mockResolvedValueOnce({data:{...original,id:'s',question:'JOIN',answer:'SQL answer'}})
  api.delete.mockResolvedValueOnce({})
  render(<Mentor plan={{selected:'Java Backend Developer'}}/>)
  expect(await screen.findByText('General answer')).toBeVisible()
  await user.type(screen.getByRole('textbox'),'unsent')
  await user.click(screen.getByRole('checkbox'))
  await user.click(screen.getByText('New chat'))
  await user.type(screen.getByLabelText('Conversation name'),'SQL')
  await user.click(screen.getByText('Create chat'))
  expect(await screen.findByRole('textbox')).toHaveValue('')
  expect(screen.queryByText('General answer')).toBeNull()
  expect(screen.getByRole('checkbox')).not.toBeChecked()
  await user.type(screen.getByRole('textbox'),'JOIN')
  await user.click(screen.getByRole('button',{name:'Send'}))
  expect(await screen.findByText('SQL answer')).toBeVisible()
  expect(api.post).toHaveBeenLastCalledWith(path+'/x',{question:'JOIN',consent:false},expect.anything())
  const confirmation = vi.spyOn(window,'confirm').mockReturnValue(true)
  await user.click(screen.getByLabelText('Delete conversation'))
  expect(await screen.findByText('General answer')).toBeVisible()
  expect(api.delete).toHaveBeenCalledWith(path+'/x')
  expect(screen.queryByText('SQL answer')).toBeNull()
  confirmation.mockRestore()
})
