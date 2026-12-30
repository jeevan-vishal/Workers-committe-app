export const config = { schedule: '0 3 * * *' }

export default async () => {
  const base = 'https://worker-committe-api.onrender.com'
  for (let i = 0; i < 2; i++) {
    try {
      const res = await fetch(`${base}/api/health`, {
        cache: 'no-store',
        signal: AbortSignal.timeout(10000),
      })
      console.log(`Wake-up ping ${i + 1} status: ${res.status}`)
    } catch (err) {
      console.warn(`Wake-up ping ${i + 1} failed: ${err.message}`)
    }
    if (i === 0) await new Promise((resolve) => setTimeout(resolve, 4000))
  }
  return new Response('ok')
}
