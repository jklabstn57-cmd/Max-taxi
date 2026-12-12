import React from 'react';
import { CarTaxiFront, ClipboardList, Headphones, LayoutDashboard, Navigation } from 'lucide-react';
import { AppStrings } from '../i18n/strings';

export type MainNavTab = 'book' | 'trips' | 'track' | 'contact' | 'fleet';

interface NavProps {
  activeTab: MainNavTab;
  strings: AppStrings;
  pendingDispatchCount: number;
  onSelect: (tab: MainNavTab) => void;
}

const NAV_ITEMS: {
  id: MainNavTab;
  testId: string;
  label: (s: AppStrings) => string;
  Icon: React.ComponentType<{ size?: number }>;
}[] = [
  { id: 'book', testId: 'nav-tab-book', label: (s) => s.tabBook, Icon: CarTaxiFront },
  { id: 'trips', testId: 'nav-tab-trips', label: (s) => s.tabTrips, Icon: ClipboardList },
  { id: 'track', testId: 'nav-tab-track', label: (s) => s.tabLiveTrack, Icon: Navigation },
  { id: 'contact', testId: 'nav-tab-contact', label: (s) => s.tabContact, Icon: Headphones },
  { id: 'fleet', testId: 'nav-tab-fleet', label: (s) => s.tabFleet, Icon: LayoutDashboard }
];

export const MobileBottomNav: React.FC<NavProps> = ({
  activeTab,
  strings,
  pendingDispatchCount,
  onSelect
}) => (
  <nav className="mt-bottom-nav mt-no-print" aria-label="Main navigation">
    {NAV_ITEMS.map(({ id, testId, label, Icon }) => {
      const active = activeTab === id;
      return (
        <button
          key={id}
          type="button"
          className={`mt-nav-item ${active ? 'active' : ''}`}
          data-testid={testId}
          aria-current={active ? 'page' : undefined}
          onClick={() => onSelect(id)}
        >
          <span className="mt-nav-icon-wrap" style={{ position: 'relative' }}>
            <Icon size={20} />
            {id === 'fleet' && pendingDispatchCount > 0 && (
              <span
                style={{
                  position: 'absolute',
                  top: -3,
                  right: 2,
                  minWidth: 16,
                  height: 16,
                  borderRadius: 999,
                  background: '#FF5252',
                  color: '#fff',
                  fontSize: 9,
                  fontWeight: 800,
                  display: 'inline-flex',
                  alignItems: 'center',
                  justifyContent: 'center',
                  padding: '0 4px'
                }}
              >
                {pendingDispatchCount}
              </span>
            )}
          </span>
          <span>{label(strings)}</span>
        </button>
      );
    })}
  </nav>
);

export const TabletSideRail: React.FC<NavProps> = ({
  activeTab,
  strings,
  pendingDispatchCount,
  onSelect
}) => (
  <aside className="mt-side-rail mt-no-print" aria-label="Sidebar navigation">
    {NAV_ITEMS.map(({ id, label, Icon }) => {
      const active = activeTab === id;
      return (
        <button
          key={id}
          type="button"
          className={`mt-nav-item ${active ? 'active' : ''}`}
          aria-current={active ? 'page' : undefined}
          onClick={() => onSelect(id)}
        >
          <span className="mt-nav-icon-wrap" style={{ position: 'relative' }}>
            <Icon size={21} />
            {id === 'fleet' && pendingDispatchCount > 0 && (
              <span
                style={{
                  position: 'absolute',
                  top: -3,
                  right: 2,
                  minWidth: 16,
                  height: 16,
                  borderRadius: 999,
                  background: '#FF5252',
                  color: '#fff',
                  fontSize: 9,
                  fontWeight: 800,
                  display: 'inline-flex',
                  alignItems: 'center',
                  justifyContent: 'center',
                  padding: '0 4px'
                }}
              >
                {pendingDispatchCount}
              </span>
            )}
          </span>
          <span>{label(strings)}</span>
        </button>
      );
    })}
  </aside>
);
