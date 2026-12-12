import fs from 'node:fs';
import path from 'node:path';
import { describe, expect, it } from 'vitest';

const WEB_ROOT = path.resolve(__dirname, '..', '..');

describe('PWA Manifest, Icons, Service Worker, Offline Fallback & Deployment Security Checks', () => {
  it('validates manifest.webmanifest standalone fields and verifies every icon file exists on disk', () => {
    const manifestPath = path.join(WEB_ROOT, 'public', 'manifest.webmanifest');
    expect(fs.existsSync(manifestPath)).toBe(true);

    const manifest = JSON.parse(fs.readFileSync(manifestPath, 'utf-8'));
    expect(manifest.name).toBe('MAX TRACK CALL TAXI & CAB SERVICE');
    expect(manifest.short_name).toBe('MAX TRACK');
    expect(manifest.display).toBe('standalone');
    expect(manifest.start_url).toBe('/?source=pwa');
    expect(manifest.scope).toBe('/');
    expect(manifest.theme_color).toBe('#030B26');
    expect(manifest.background_color).toBe('#030B26');

    const sizes = manifest.icons.map((i: { sizes: string }) => i.sizes);
    expect(sizes).toContain('192x192');
    expect(sizes).toContain('512x512');
    expect(manifest.icons.some((i: { purpose?: string }) => i.purpose === 'maskable')).toBe(true);

    for (const icon of manifest.icons as { src: string }[]) {
      const iconFile = path.join(WEB_ROOT, 'public', icon.src.replace(/^\//, ''));
      expect(fs.existsSync(iconFile)).toBe(true);
      expect(fs.statSync(iconFile).size).toBeGreaterThan(500);
    }
  });

  it('validates Service Worker precache, offline fallback, and SKIP_WAITING update logic', () => {
    const swPath = path.join(WEB_ROOT, 'public', 'sw.js');
    const offlinePath = path.join(WEB_ROOT, 'public', 'offline.html');
    expect(fs.existsSync(swPath)).toBe(true);
    expect(fs.existsSync(offlinePath)).toBe(true);

    const swCode = fs.readFileSync(swPath, 'utf-8');
    expect(swCode).toContain('/offline.html');
    expect(swCode).toContain('SKIP_WAITING');
    expect(swCode).toContain("addEventListener('fetch'");
    expect(swCode).toContain('firestore.googleapis.com');

    const offlineHtml = fs.readFileSync(offlinePath, 'utf-8');
    expect(offlineHtml).toContain('MAX');
    expect(offlineHtml).toContain('0451-2 888 777');
    expect(offlineHtml).toContain('JK LABS TN57');
  });

  it('validates vercel.json SPA fallback & PWA cache headers and .gitignore security exclusions', () => {
    const vercelCfg = JSON.parse(fs.readFileSync(path.join(WEB_ROOT, 'vercel.json'), 'utf-8'));
    expect(vercelCfg.buildCommand).toBe('npm run build');
    expect(vercelCfg.outputDirectory).toBe('dist');
    expect(vercelCfg.rewrites.some((r: { destination: string }) => r.destination === '/index.html')).toBe(true);
    expect(vercelCfg.headers.some((h: { source: string }) => h.source === '/sw.js')).toBe(true);

    const gitignore = fs.readFileSync(path.join(WEB_ROOT, '.gitignore'), 'utf-8');
    expect(gitignore).toContain('.env.local');
    expect(gitignore).toContain('*service-account*.json');
    expect(gitignore).toContain('google-services.json');

    const envExample = fs.readFileSync(path.join(WEB_ROOT, '.env.example'), 'utf-8');
    expect(envExample).toContain('VITE_FIREBASE_API_KEY=YOUR_FIREBASE_WEB_API_KEY');
    expect(envExample).toContain('ai-studio-android-maxtrack-9f29afcc-dc14-4862-af91-07cf632dbfd3');
  });
});
