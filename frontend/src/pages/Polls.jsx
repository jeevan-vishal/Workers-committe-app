import { useEffect, useRef, useState } from 'react'
import { useTranslation } from 'react-i18next'
import { MessageSquarePlus, Send, Pencil, Trash2 } from 'lucide-react'
import { useAuth } from '../context/AuthContext'
import { api } from '../services/api'

export default function Polls() {
  const { t } = useTranslation()
  const { member } = useAuth()
  const isAdmin = ['ADMIN', 'SUPER_ADMIN'].includes(member?.role)
  const [list, setList] = useState([])
  const [showForm, setShowForm] = useState(false)
  const [form, setForm] = useState({ title: '', content: '' })
  const [replies, setReplies] = useState({})
  const [editingThread, setEditingThread] = useState(null)
  const [editingMsg, setEditingMsg] = useState(null)
  const bottomRef = useRef(null)

  const load = () => api.getDiscussions().then(setList).catch(() => {})
  useEffect(() => { load() }, [])

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: 'smooth' })
  }, [list])

  const roleLabel = (m) =>
    m.committee_role
      ? t(m.committee_role.toLowerCase())
      : m.role === 'ADMIN'
        ? t('admin_role')
        : t('member_role')

  const who = (role, committeeRole) =>
    committeeRole
      ? t(committeeRole.toLowerCase())
      : role === 'ADMIN'
        ? t('admin_role')
        : t('member_role')

  async function submitDiscussion(e) {
    e.preventDefault()
    try {
      await api.createDiscussion({ title: form.title, content: form.content })
      setForm({ title: '', content: '' })
      setShowForm(false)
      load()
    } catch (err) {
      window.alert(err.message)
    }
  }

  async function submitReply(discussionId, e) {
    e.preventDefault()
    const content = (replies[discussionId] || '').trim()
    if (!content) return
    try {
      await api.addDiscussionMessage(discussionId, { content })
      setReplies({ ...replies, [discussionId]: '' })
      load()
    } catch (err) {
      window.alert(err.message)
    }
  }

  const canEdit = (authorEmployeeId) => member?.employeeId && authorEmployeeId === member.employeeId

  async function saveThreadEdit() {
    try {
      await api.updateDiscussion(editingThread.id, {
        title: editingThread.title,
        content: editingThread.content,
      })
      setEditingThread(null)
      load()
    } catch (err) {
      window.alert(err.message)
    }
  }

  async function deleteThread(d) {
    if (!window.confirm(t('delete_discussion_confirm'))) return
    try {
      await api.deleteDiscussion(d.id)
      load()
    } catch (err) {
      window.alert(err.message)
    }
  }

  async function saveMessageEdit() {
    try {
      await api.updateDiscussionMessage(editingMsg.discussionId, editingMsg.messageId, {
        content: editingMsg.text,
      })
      setEditingMsg(null)
      load()
    } catch (err) {
      window.alert(err.message)
    }
  }

  async function deleteMessage(d, msg) {
    if (!window.confirm(t('delete_message_confirm'))) return
    try {
      await api.deleteDiscussionMessage(d.id, msg.id)
      load()
    } catch (err) {
      window.alert(err.message)
    }
  }

  return (
    <div className="app-shell">
      {isAdmin && (
        <div className="card">
          <button className="btn btn-accent btn-block" onClick={() => setShowForm(!showForm)}>
            <MessageSquarePlus size={16} style={{ verticalAlign: '-2px', marginRight: 6 }} />
            {showForm ? t('cancel') : t('start_discussion')}
          </button>
          {showForm && (
            <form onSubmit={submitDiscussion} style={{ marginTop: 12 }}>
              <input className="input" placeholder={t('discussion_title')} required
                     value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} />
              <textarea className="input" placeholder={t('discussion_message')} rows={4} required
                        value={form.content} onChange={(e) => setForm({ ...form, content: e.target.value })} />
              <button className="btn btn-primary btn-block">{t('publish')}</button>
            </form>
          )}
        </div>
      )}

      {list.length === 0 && <p className="empty" style={{ textAlign: 'center', padding: 24 }}>{t('no_discussions')}</p>}

      {list.map((d) => (
        <div key={d.id} className="disc-thread">
          <div className="disc-card">
            <div className="disc-head">
              <div className="disc-author">
                <strong style={{ fontSize: 14 }}>{d.title}</strong>
                <span className="badge badge-in_progress">{who(d.createdByRole, d.createdByCommitteeRole)}</span>
              </div>
            </div>

            <div className="disc-body">
              <div className="disc-msg" style={{ margin: 0 }}>
                <div className="disc-bubble">
                  {editingThread?.id === d.id ? (
                    <div className="disc-edit">
                      <input className="input" value={editingThread.title} required
                             placeholder={t('discussion_title')}
                             onChange={(e) => setEditingThread({ ...editingThread, title: e.target.value })} />
                      <textarea className="input" rows={3} value={editingThread.content} required
                                placeholder={t('discussion_message')}
                                onChange={(e) => setEditingThread({ ...editingThread, content: e.target.value })} />
                      <div className="disc-actions">
                        <button className="btn btn-primary btn-sm" onClick={saveThreadEdit}>{t('save')}</button>
                        <button className="btn btn-outline btn-sm" onClick={() => setEditingThread(null)}>{t('cancel')}</button>
                      </div>
                    </div>
                  ) : (
                    <>
                      <b>{d.createdByName}</b>
                      <p>{d.content}</p>
                      <small>{new Date(d.createdAt).toLocaleString()}</small>
                      {canEdit(d.createdByEmployeeId) && (
                        <div className="disc-actions">
                          <button className="btn btn-outline btn-sm" title={t('edit')}
                                  onClick={() => setEditingThread({ id: d.id, title: d.title, content: d.content })}>
                            <Pencil size={12} style={{ verticalAlign: '-1px', marginRight: 4 }} /> {t('edit')}
                          </button>
                          <button className="btn btn-outline btn-sm" title={t('delete')}
                                  onClick={() => deleteThread(d)}>
                            <Trash2 size={12} style={{ verticalAlign: '-1px', marginRight: 4 }} /> {t('delete')}
                          </button>
                        </div>
                      )}
                    </>
                  )}
                </div>
              </div>
            </div>

            {d.messages && d.messages.length > 0 && (
              <div className="disc-sep" />
            )}
            {d.messages && d.messages.map((msg) => (
              <div key={msg.id} className="disc-msg">
                <div className={`disc-bubble ${msg.authorEmployeeId === member?.employeeId ? 'mine' : ''}`}>
                  {editingMsg?.discussionId === d.id && editingMsg?.messageId === msg.id ? (
                    <div className="disc-edit">
                      <textarea className="input" rows={3} value={editingMsg.text} required
                                autoFocus
                                onChange={(e) => setEditingMsg({ ...editingMsg, text: e.target.value })} />
                      <div className="disc-actions">
                        <button className="btn btn-sm btn-primary" onClick={saveMessageEdit}>{t('save')}</button>
                        <button className="btn btn-sm btn-outline" onClick={() => setEditingMsg(null)}>{t('cancel')}</button>
                      </div>
                    </div>
                  ) : (
                    <>
                      <b>{msg.authorName} · {who(msg.authorRole, msg.authorCommitteeRole)}</b>
                      <p>{msg.content}</p>
                      <small>{new Date(msg.createdAt).toLocaleString()}</small>
                      {canEdit(msg.authorEmployeeId) && (
                        <div className="disc-actions">
                          <button className="btn btn-outline btn-sm" title={t('edit')}
                                  onClick={() => setEditingMsg({ discussionId: d.id, messageId: msg.id, text: msg.content })}>
                            <Pencil size={12} style={{ verticalAlign: '-1px', marginRight: 4 }} /> {t('edit')}
                          </button>
                          <button className="btn btn-outline btn-sm" title={t('delete')}
                                  onClick={() => deleteMessage(d, msg)}>
                            <Trash2 size={12} style={{ verticalAlign: '-1px', marginRight: 4 }} /> {t('delete')}
                          </button>
                        </div>
                      )}
                    </>
                  )}
                </div>
              </div>
            ))}

            <div className="disc-reply">
              <input className="input" placeholder={t('reply_placeholder')}
                     value={replies[d.id] || ''}
                     onChange={(e) => setReplies({ ...replies, [d.id]: e.target.value })}
                     onKeyDown={(e) => { if (e.key === 'Enter') submitReply(d.id, e) }} />
              <button className="btn btn-primary" onClick={(e) => submitReply(d.id, e)}>
                <Send size={15} />
              </button>
            </div>
          </div>
        </div>
      ))}

      <div ref={bottomRef} />
    </div>
  )
}