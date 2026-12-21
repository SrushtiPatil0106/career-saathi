import { describe, expect, it, vi } from 'vitest'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router-dom'
import App from '../App'
import { current, remember } from '../api/client'
import { checkHealth } from '../api/health'

vi.mock('../api/health', () => ({ checkHealth: vi.fn() }))

function mount(path = '/') {
  return render(<MemoryRouter initialEntries={[path]}><App /></MemoryRouter>)
}

describe('Landing page', () => {
  it('uses the PrepToPlaced wordmark on both home links', async () => {
    checkHealth.mockResolvedValueOnce()
    mount()
    await screen.findByText('API connected')
    const links = screen.getAllByRole('link', { name: 'PrepToPlaced' })
    expect(links).toHaveLength(2)
    links.forEach(link => expect(link).toHaveTextContent('PrepToPlaced'))
  })

  it('drops tokens issued before the rename and clears the new session on sign-out', () => {
    sessionStorage.setItem('saathi', JSON.stringify({ token: 'old' }))
    expect(current()).toBeNull()
    remember({ token: 'new' })
    expect(current()).toEqual({ token: 'new' })
    expect(sessionStorage.getItem('saathi')).toBeNull()
    remember(null)
    expect(current()).toBeNull()
  })

  it('displays pending and successful API checks', async () => {
    checkHealth.mockResolvedValueOnce()
    mount()
    expect(screen.getByRole('status')).toHaveTextContent('Checking API')
    expect(await screen.findByText('API connected')).toBeVisible()
  })

  it('keeps career descriptions available during an outage and retries', async () => {
    const user = userEvent.setup()
    checkHealth.mockRejectedValueOnce(new Error('offline')).mockResolvedValueOnce()
    mount()
    expect(await screen.findByText('API unavailable')).toBeVisible()
    await user.click(screen.getByRole('button', { name: /View all 10 paths/ }))
    expect(screen.getByText('Android Developer')).toBeVisible()
    await user.click(screen.getByRole('button', { name: 'Check API again' }))
    expect(await screen.findByText('API connected')).toBeVisible()
  })

  it('remembers an explicit dark theme choice locally', async () => {
    const user = userEvent.setup()
    checkHealth.mockResolvedValueOnce()
    mount()
    await user.click(screen.getByRole('button', { name: 'Switch to dark mode' }))
    expect(document.documentElement.dataset.theme).toBe('dark')
    expect(localStorage.getItem('theme')).toBe('dark')
  })

  it('offers a way home from an unknown route', () => {
    mount('/missing')
    expect(screen.getByRole('link', { name: /Back/ })).toHaveAttribute('href', '/')
  })
})
