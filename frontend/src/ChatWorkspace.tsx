import { useState, useSyncExternalStore } from 'react'
import { ChevronUp, MessagesSquare, X } from 'lucide-react'
import { OfferChatDock, type OfferChatTarget } from './OfferChat'

export type ChatWindow = OfferChatTarget & { minimized: boolean; unread: number }

function subscribeResize(callback: () => void) {
  window.addEventListener('resize', callback)
  return () => window.removeEventListener('resize', callback)
}

function windowCapacity() {
  if (window.innerWidth >= 1250) return 3
  if (window.innerWidth >= 850) return 2
  return 1
}

function unreadLabel(count: number) {
  return count ? `, novih poruka: ${count}` : ''
}

function UnreadCount({ count }: { count: number }) {
  return count > 0 ? <span className="chat-unread" aria-hidden="true">{count > 99 ? '99+' : count}</span> : null
}

export function ChatWorkspace({ chats, studentId, studentName, connectionRevision,
  onShow, onMinimize, onClose, onUnread, onRead }: {
  chats: ChatWindow[]
  studentId: number
  studentName: string
  connectionRevision: number
  onShow: (offerId: number) => void
  onMinimize: (offerId: number) => void
  onClose: (offerId: number) => void
  onUnread: (offerId: number, count: number) => void
  onRead: (offerId: number) => void
}) {
  const capacity = useSyncExternalStore(subscribeResize, windowCapacity, () => 1)
  const [listOpen, setListOpen] = useState(false)
  const visible = new Set(chats.filter((chat) => !chat.minimized).slice(-capacity).map((chat) => chat.offerId))
  const shortcuts = chats.filter((chat) => !visible.has(chat.offerId)).slice(-capacity)
  const totalUnread = chats.reduce((total, chat) => total + chat.unread, 0)

  function show(offerId: number) {
    setListOpen(false)
    onShow(offerId)
  }

  function closeList() {
    setListOpen(false)
    document.getElementById('chat-workspace-launcher')?.focus({ preventScroll: true })
  }

  return (
    <div className="chat-workspace" role="region" aria-label="Grupni razgovori">
      <div className="chat-window-row">
        {chats.map((chat) => (
          <OfferChatDock key={chat.offerId} target={chat} studentId={studentId} studentName={studentName}
            connectionRevision={connectionRevision} expanded={visible.has(chat.offerId)}
            onMinimize={onMinimize} onClose={onClose}
            onUnread={onUnread} onRead={onRead} />
        ))}
      </div>
      <div className="chat-tray">
        {shortcuts.map((chat) => (
          <button className="chat-tray-button" id={`chat-shortcut-${chat.offerId}`} type="button" key={chat.offerId}
            aria-label={`Otvori čet za ponudu ${chat.offerId}${unreadLabel(chat.unread)}`}
            onClick={() => show(chat.offerId)}>
            <span>{chat.title}</span>
            <UnreadCount count={chat.unread} />
            <ChevronUp size={14} aria-hidden="true" />
          </button>
        ))}
        <button className="chat-tray-button chat-list-toggle" id="chat-workspace-launcher" type="button"
          aria-expanded={listOpen} aria-controls="open-chat-list"
          aria-label={`Razgovori, otvorenih: ${chats.length}${unreadLabel(totalUnread)}`}
          onClick={() => setListOpen((value) => !value)}>
          <MessagesSquare size={17} aria-hidden="true" />
          <span>Razgovori</span>
          <span className="chat-open-count" aria-hidden="true">{chats.length}</span>
          <UnreadCount count={totalUnread} />
        </button>
      </div>
      <section className="chat-list-panel" id="open-chat-list" hidden={!listOpen} aria-labelledby="chat-list-title"
        onKeyDown={(event) => { if (event.key === 'Escape') closeList() }}>
        <div className="chat-list-header">
          <h2 id="chat-list-title">Otvoreni razgovori</h2>
          <button type="button" className="chat-dock-control" aria-label="Zatvori listu razgovora" onClick={closeList}>
            <X size={17} aria-hidden="true" />
          </button>
        </div>
        <ul className="chat-list">
          {[...chats].reverse().map((chat) => (
            <li key={chat.offerId}>
              <button type="button" className="chat-list-item" onClick={() => show(chat.offerId)}
                aria-label={`Prikaži razgovor za ponudu ${chat.offerId}${unreadLabel(chat.unread)}`}>
                <span><strong>{chat.title} · #{chat.offerId}</strong>
                  <small>{visible.has(chat.offerId) ? 'Otvoren prozor' : 'Umanjen prozor'}</small>
                </span>
                <UnreadCount count={chat.unread} />
              </button>
              <button className="chat-dock-control" type="button"
                aria-label={`Ukloni razgovor za ponudu ${chat.offerId}`} onClick={() => onClose(chat.offerId)}>
                <X size={15} aria-hidden="true" />
              </button>
            </li>
          ))}
        </ul>
        <a className="chat-list-link" href="#razgovori" onClick={() => setListOpen(false)}>Svi razgovori</a>
      </section>
    </div>
  )
}
