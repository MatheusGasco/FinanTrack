
import React, { useState } from 'react';
import { api } from '../../services/api';
import {
  X,
  Send,
  CheckCircle,
  AlertCircle,
} from 'lucide-react';

interface SupportModalProps {
  isOpen: boolean;
  onClose: () => void;
  isVisitor?: boolean;
}

export const SupportModal: React.FC<SupportModalProps> = ({
  isOpen,
  onClose,
  isVisitor = false,
}) => {
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [supportType, setSupportType] = useState<'SUGESTAO' | 'RECLAMACAO'>('SUGESTAO');
  const [subject, setSubject] = useState('');
  const [message, setMessage] = useState('');
  const [sending, setSending] = useState(false);
  const [success, setSuccess] = useState('');
  const [error, setError] = useState('');

  if (!isOpen) return null;

  const closeSupport = () => {
    if (sending) return;

    setName('');
    setEmail('');
    setSupportType('SUGESTAO');
    setSubject('');
    setMessage('');
    setSuccess('');
    setError('');
    onClose();
  };

  const handleSupportSubmit = async (
    event: React.FormEvent<HTMLFormElement>
  ) => {
    event.preventDefault();

    setSending(true);
    setSuccess('');
    setError('');

    try {
      const response = await api.post('/support', {
        ...(isVisitor ? {
          name: name.trim(),
          email: email.trim(),
        } : {}),
        type: supportType,
        subject: subject.trim(),
        message: message.trim(),
      });

      setSuccess(
        response.data?.message ||
        'Mensagem enviada com sucesso! Obrigado pelo contato.'
      );

      setName('');
      setEmail('');
      setSubject('');
      setMessage('');
    } catch (err: any) {
      setError(
        err.response?.data?.message ||
        'Não foi possível enviar sua mensagem. Tente novamente.'
      );
    } finally {
      setSending(false);
    }
  };

  return (
    <div
      className="fixed inset-0 z-[100] flex items-center justify-center bg-black/70 backdrop-blur-sm p-4"
      onMouseDown={(event) => {
        if (event.target === event.currentTarget) closeSupport();
      }}
    >
      <div className="w-full max-w-lg max-h-[90vh] overflow-y-auto bg-slate-900 border border-slate-700 rounded-2xl shadow-2xl">
        <div className="flex items-center justify-between px-6 py-5 border-b border-slate-800">
          <div>
            <h2 className="text-lg font-bold text-slate-100">
              Suporte FinanTrack
            </h2>
            <p className="text-sm text-slate-400 mt-1">
              Envie uma sugestão ou reclamação.
            </p>
          </div>

          <button
            type="button"
            onClick={closeSupport}
            disabled={sending}
            className="p-2 rounded-lg text-slate-400 hover:text-slate-100 hover:bg-slate-800 transition-colors disabled:opacity-50"
            aria-label="Fechar suporte"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        <form onSubmit={handleSupportSubmit} className="p-6 space-y-5">
          {isVisitor && (
            <>
              <div>
                <label
                  htmlFor="support-name"
                  className="block text-sm font-medium text-slate-300 mb-2"
                >
                  Nome
                </label>

                <input
                  id="support-name"
                  type="text"
                  value={name}
                  onChange={(event) => setName(event.target.value)}
                  maxLength={100}
                  required
                  placeholder="Informe seu nome"
                  className="w-full px-4 py-3 rounded-lg bg-slate-800 border border-slate-700 text-slate-100 placeholder:text-slate-500 focus:outline-none focus:ring-2 focus:ring-emerald-500"
                />
              </div>

              <div>
                <label
                  htmlFor="support-email"
                  className="block text-sm font-medium text-slate-300 mb-2"
                >
                  E-mail
                </label>

                <input
                  id="support-email"
                  type="email"
                  value={email}
                  onChange={(event) => setEmail(event.target.value)}
                  maxLength={254}
                  required
                  placeholder="seuemail@exemplo.com"
                  className="w-full px-4 py-3 rounded-lg bg-slate-800 border border-slate-700 text-slate-100 placeholder:text-slate-500 focus:outline-none focus:ring-2 focus:ring-emerald-500"
                />
              </div>
            </>
          )}

          <div>
            <label className="block text-sm font-medium text-slate-300 mb-2">
              Tipo de contato
            </label>

            <div className="grid grid-cols-2 gap-3">
              <button
                type="button"
                onClick={() => setSupportType('SUGESTAO')}
                className={`py-2.5 px-3 rounded-lg border text-sm font-medium transition-colors ${
                  supportType === 'SUGESTAO'
                    ? 'bg-emerald-600/20 border-emerald-500 text-emerald-400'
                    : 'bg-slate-800 border-slate-700 text-slate-300 hover:bg-slate-700'
                }`}
              >
                Sugestão
              </button>

              <button
                type="button"
                onClick={() => setSupportType('RECLAMACAO')}
                className={`py-2.5 px-3 rounded-lg border text-sm font-medium transition-colors ${
                  supportType === 'RECLAMACAO'
                    ? 'bg-rose-600/20 border-rose-500 text-rose-400'
                    : 'bg-slate-800 border-slate-700 text-slate-300 hover:bg-slate-700'
                }`}
              >
                Reclamação
              </button>
            </div>
          </div>

          <div>
            <label
              htmlFor="support-subject"
              className="block text-sm font-medium text-slate-300 mb-2"
            >
              Assunto
            </label>

            <input
              id="support-subject"
              type="text"
              value={subject}
              onChange={(event) => setSubject(event.target.value)}
              maxLength={120}
              required
              placeholder="Informe o assunto"
              className="w-full px-4 py-3 rounded-lg bg-slate-800 border border-slate-700 text-slate-100 placeholder:text-slate-500 focus:outline-none focus:ring-2 focus:ring-emerald-500"
            />
          </div>

          <div>
            <label
              htmlFor="support-message"
              className="block text-sm font-medium text-slate-300 mb-2"
            >
              Mensagem
            </label>

            <textarea
              id="support-message"
              value={message}
              onChange={(event) => setMessage(event.target.value)}
              maxLength={3000}
              required
              rows={5}
              placeholder="Descreva sua sugestão ou reclamação..."
              className="w-full px-4 py-3 rounded-lg bg-slate-800 border border-slate-700 text-slate-100 placeholder:text-slate-500 focus:outline-none focus:ring-2 focus:ring-emerald-500 resize-y"
            />

            <p className="text-xs text-slate-500 text-right mt-1">
              {message.length}/3000
            </p>
          </div>

          {success && (
            <div className="flex items-start gap-2 p-3 rounded-lg bg-emerald-500/10 border border-emerald-500/20 text-emerald-400 text-sm">
              <CheckCircle className="w-5 h-5 flex-shrink-0" />
              <span>{success}</span>
            </div>
          )}

          {error && (
            <div className="flex items-start gap-2 p-3 rounded-lg bg-rose-500/10 border border-rose-500/20 text-rose-400 text-sm">
              <AlertCircle className="w-5 h-5 flex-shrink-0" />
              <span>{error}</span>
            </div>
          )}

          <button
            type="submit"
            disabled={
              sending ||
              !subject.trim() ||
              !message.trim() ||
              (isVisitor && (!name.trim() || !email.trim()))
            }
            className="w-full flex items-center justify-center gap-2 py-3 px-4 rounded-xl text-sm font-semibold text-white bg-gradient-to-r from-emerald-600 to-blue-600 hover:from-emerald-500 hover:to-blue-500 disabled:opacity-50 disabled:cursor-not-allowed transition-all"
          >
            <Send className="w-4 h-4" />
            {sending ? 'Enviando...' : 'Enviar mensagem'}
          </button>

          <p className="text-xs text-slate-500 text-center">
            Sua mensagem será enviada diretamente à equipe do FinanTrack.
          </p>
        </form>
      </div>
    </div>
  );
};
