
import React, { useEffect, useState } from 'react';
import { useAuth } from '../../contexts/AuthContext';
import { SupportModal } from './SupportModal';
import {
  LayoutDashboard,
  Receipt,
  TrendingUp,
  Wallet,
  LogOut,
  User as UserIcon,
  BriefcaseBusiness,
  ChevronDown,
  Sun,
  Moon,
  Headphones,
  Download,
} from 'lucide-react';

interface BeforeInstallPromptEvent extends Event {
  readonly platforms: string[];
  prompt: () => Promise<void>;
  userChoice: Promise<{
    outcome: 'accepted' | 'dismissed';
    platform: string;
  }>;
}

interface NavbarProps {
  currentTab: string;
  onTabChange: (tab: string) => void;
  theme: 'dark' | 'light';
  onToggleTheme: () => void;
}

export const Navbar: React.FC<NavbarProps> = ({
  currentTab,
  onTabChange,
  theme,
  onToggleTheme,
}) => {
  const { user, logout } = useAuth();

  const [menuOpen, setMenuOpen] = useState(false);
  const [supportOpen, setSupportOpen] = useState(false);
  const [installPrompt, setInstallPrompt] =
    useState<BeforeInstallPromptEvent | null>(null);
  const [appInstalled, setAppInstalled] = useState(false);

  useEffect(() => {
    const handleBeforeInstallPrompt = (event: Event) => {
      event.preventDefault();
      setInstallPrompt(event as BeforeInstallPromptEvent);
    };

    const handleAppInstalled = () => {
      setAppInstalled(true);
      setInstallPrompt(null);
    };

    window.addEventListener(
      'beforeinstallprompt',
      handleBeforeInstallPrompt,
    );

    window.addEventListener('appinstalled', handleAppInstalled);

    return () => {
      window.removeEventListener(
        'beforeinstallprompt',
        handleBeforeInstallPrompt,
      );

      window.removeEventListener('appinstalled', handleAppInstalled);
    };
  }, []);

  const navItems = [
    { id: 'dashboard', label: 'Dashboard', icon: LayoutDashboard },
    { id: 'transactions', label: 'Transações', icon: Receipt },
    { id: 'investments', label: 'Investimentos', icon: TrendingUp },
    { id: 'accounts', label: 'Contas', icon: Wallet },
    { id: 'consultoria', label: 'Consultoria', icon: BriefcaseBusiness },
  ];

  const openSupport = () => {
    setMenuOpen(false);
    setSupportOpen(true);
  };

  const handleInstallApp = async () => {
    setMenuOpen(false);

    if (appInstalled) {
      window.alert('O FinanTrack já está instalado neste dispositivo.');
      return;
    }

    if (installPrompt) {
      try {
        await installPrompt.prompt();

        const choice = await installPrompt.userChoice;

        if (choice.outcome === 'accepted') {
          setInstallPrompt(null);
        } else {
          setInstallPrompt(null);
        }
      } catch {
        window.alert(
          'Não foi possível iniciar a instalação. Tente pelo menu do navegador.',
        );
      }

      return;
    }

    const isIOS =
      /iphone|ipad|ipod/i.test(navigator.userAgent) ||
      (navigator.platform === 'MacIntel' && navigator.maxTouchPoints > 1);

    if (isIOS) {
      window.alert(
        'Para instalar o FinanTrack no iPhone ou iPad:\n\n' +
          '1. Abra o FinanTrack pelo Safari.\n' +
          '2. Toque no botão Compartilhar.\n' +
          '3. Selecione "Adicionar à Tela de Início".\n' +
          '4. Confirme em "Adicionar".',
      );
      return;
    }

    window.alert(
      'Para instalar o FinanTrack neste dispositivo:\n\n' +
        '1. Abra o menu do navegador (três pontos).\n' +
        '2. Procure por "Instalar FinanTrack" ou "Instalar aplicativo".\n' +
        '3. Selecione a opção e confirme a instalação.\n\n' +
        'No computador, também pode aparecer um ícone de instalação na barra de endereço.',
    );
  };

  return (
    <>
      <header className="sticky top-0 z-40 w-full border-b border-slate-800 bg-slate-900/90 backdrop-blur-md">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <div className="flex items-center justify-between h-16">
            <div className="flex items-center gap-8">
              <div className="flex items-center gap-3">
                <div className="w-10 h-10 rounded-xl bg-gradient-to-tr from-emerald-500 to-blue-600 flex items-center justify-center shadow-lg shadow-emerald-500/20">
                  <TrendingUp className="w-5 h-5 text-white" />
                </div>

                <div>
                  <span className="text-lg font-bold bg-gradient-to-r from-white via-slate-200 to-emerald-400 bg-clip-text text-transparent">
                    FinanTrack
                  </span>

                  <span className="hidden sm:inline-block ml-2 text-xs uppercase tracking-wider font-semibold text-emerald-400 bg-emerald-950/60 px-2 py-0.5 rounded border border-emerald-800/40">
                    B3 & Finanças
                  </span>
                </div>
              </div>

              <nav className="hidden md:flex space-x-1">
                {navItems.map((item) => {
                  const Icon = item.icon;
                  const active = currentTab === item.id;

                  return (
                    <button
                      key={item.id}
                      onClick={() => onTabChange(item.id)}
                      className={`flex items-center gap-2 px-3 py-2 rounded-lg text-sm font-medium transition-all ${
                        active
                          ? 'bg-blue-600/20 text-blue-400 border border-blue-500/30 shadow-sm'
                          : 'text-slate-400 hover:text-slate-200 hover:bg-slate-800/60'
                      }`}
                    >
                      <Icon className="w-4 h-4" />
                      {item.label}
                    </button>
                  );
                })}
              </nav>
            </div>

            <div className="flex items-center gap-3">
              <div className="relative">
                <button
                  type="button"
                  onClick={() => setMenuOpen(!menuOpen)}
                  aria-expanded={menuOpen}
                  className="flex items-center gap-2 bg-slate-800/60 hover:bg-slate-800 px-3 py-2 rounded-lg border border-slate-700/60 transition-colors"
                >
                  <UserIcon className="w-4 h-4 text-emerald-400" />

                  <span className="text-sm font-medium text-slate-200 max-w-[150px] sm:max-w-none truncate">
                    {user?.name?.trim().split(/\s+/)[0]}
                  </span>

                  <ChevronDown
                    className={`w-4 h-4 text-slate-400 transition-transform ${
                      menuOpen ? 'rotate-180' : ''
                    }`}
                  />
                </button>

                {menuOpen && (
                  <div className="absolute right-0 mt-2 w-64 bg-slate-800 border border-slate-700 rounded-xl shadow-2xl overflow-hidden z-50">
                    <div className="px-4 py-3 border-b border-slate-700">
                      <p className="text-sm font-semibold text-slate-100 truncate">
                        {user?.name}
                      </p>
                      <p className="text-xs text-slate-400 truncate">
                        {user?.email}
                      </p>
                    </div>

                    <button
                      type="button"
                      onClick={handleInstallApp}
                      className="w-full flex items-center gap-3 px-4 py-3 text-sm text-slate-200 hover:bg-slate-700/60 transition-colors"
                    >
                      <Download className="w-4 h-4 text-emerald-400" />

                      <span className="flex-1 text-left">
                        {appInstalled
                          ? 'FinanTrack instalado'
                          : 'Instalar FinanTrack'}
                      </span>
                    </button>

                    <button
                      type="button"
                      onClick={() => {
                        onToggleTheme();
                        setMenuOpen(false);
                      }}
                      className="w-full flex items-center gap-3 px-4 py-3 text-sm text-slate-200 hover:bg-slate-700/60 transition-colors"
                    >
                      {theme === 'dark' ? (
                        <Sun className="w-4 h-4 text-amber-400" />
                      ) : (
                        <Moon className="w-4 h-4 text-blue-400" />
                      )}

                      <span className="flex-1 text-left">
                        Tema da aplicação
                      </span>

                      <span className="text-xs text-slate-400">
                        {theme === 'dark' ? 'Escuro' : 'Claro'}
                      </span>
                    </button>

                    <button
                      type="button"
                      onClick={openSupport}
                      className="w-full flex items-center gap-3 px-4 py-3 text-sm text-slate-200 hover:bg-slate-700/60 transition-colors"
                    >
                      <Headphones className="w-4 h-4 text-emerald-400" />
                      Suporte
                    </button>
                  </div>
                )}
              </div>

              <button
                onClick={logout}
                title="Sair da conta"
                className="p-2 text-slate-400 hover:text-rose-400 hover:bg-rose-500/10 rounded-lg transition-colors"
              >
                <LogOut className="w-5 h-5" />
              </button>
            </div>
          </div>

          <div className="md:hidden flex w-full items-stretch justify-between gap-1 py-2 px-1 border-t border-slate-800/60">
            {navItems.map((item) => {
              const Icon = item.icon;
              const active = currentTab === item.id;

              return (
                <button
                  key={item.id}
                  onClick={() => onTabChange(item.id)}
                  className={`flex flex-1 min-w-0 flex-col items-center justify-center gap-1 py-1 px-0.5 rounded-lg text-[11px] leading-tight text-center font-medium ${
                    active ? 'text-blue-400' : 'text-slate-400'
                  }`}
                >
                  <Icon className="w-4 h-4" />
                  {item.label}
                </button>
              );
            })}
          </div>
        </div>
      </header>

      <SupportModal
        isOpen={supportOpen}
        onClose={() => setSupportOpen(false)}
      />
    </>
  );
};
