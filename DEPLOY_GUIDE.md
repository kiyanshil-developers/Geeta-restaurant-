# Geetha Restaurant — Production Deployment Guide

Repo target: `harshilporwal22-beep/Geeta-restaurant-` (`main` branch) → Netlify (`geeta-restaurant.netlify.app`)

## Included Files
- `index.html` — Complete self-contained QR ordering app (Customer Menu, 9:16 Reels, AI Chef, Orders with **End Dinner & Ask for Bill**, WhatsApp Invoice, Google Review prompt, Kitchen KDS, Host Console, Owner QR + Google Sheets/Reviews Panel, Developer Console with separate Vesu/Bhatar stops, Redis cache layer, lazy-loaded photos, debounced search).
- `_redirects` — SPA fallback (`/* /index.html 200`).
- `_headers` — Security headers (CSP, HSTS, X-Frame-Options, X-Content-Type-Options, Referrer-Policy).
- `netlify.toml` + `package.json` + `netlify/functions/redis-cache.js` — Real server-side Upstash Redis caching API.
- `GOOGLE_SHEETS_SCRIPT.gs` — Ready-to-deploy Google Apps Script for Vesu & Bhatar Google Sheets live logging.
- `.env.example` — Template for Netlify environment variables.

## Quick Deploy Steps
1. Push all files from this zip to `harshilporwal22-beep/Geeta-restaurant-` (`main`).
2. In Netlify **Environment variables**, add `UPSTASH_REDIS_REST_URL`, `UPSTASH_REDIS_REST_TOKEN`, and `CACHE_ADMIN_KEY` (optional but recommended for Redis edge caching).
3. Deploy `GOOGLE_SHEETS_SCRIPT.gs` once for Vesu and once for Bhatar, then paste both Web App URLs (and Place IDs / Review URLs) inside **Owner Dashboard → Google Sheets & Google Reviews**.
4. Open **Owner Dashboard → QR Code Management Panel** to download (SVG/PNG) or print table QR standees (`?branch=vesu&table=T1` .. `T12` and Bhatar).
