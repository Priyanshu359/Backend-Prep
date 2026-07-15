1. The problem before rate limiters existed
   Your StudyIQ backend has an OTP endpoint. Sending one SMS costs money and your SMS provider allows 100 messages/sec. One buggy mobile app build (or one attacker with a for loop) hits /send-otp 5,000 times in 10 seconds. Nothing in HTTP stops them — the protocol happily delivers every request. Your Tomcat threads fill up serving garbage, your SMS bill explodes, and legitimate users get errors.
   The realization: the server needs to be able to say "no" based on how often you've asked, not what you asked. That's all a rate limiter is: memory of recent requests + a rule.
2. The naive first attempt: fixed window
   The obvious design: "5 requests per second means: keep a counter per client, reset it every second."
   window 12:00:00 → count = 0..5, reject after 5
   window 12:00:01 → reset to 0
   Now the famous boundary problem, with numbers. Limit: 5/sec. A client sends 5 requests at 12:00:00.900 (end of window 1) and 5 more at 12:00:01.100 (start of window 2). Both windows say "fine, only 5 each." But look at the actual timeline: 10 requests landed within 200 milliseconds. Your "5 per second" limit just allowed 10x the intended instantaneous rate. If the thing you're protecting is a fragile downstream, you just failed at the one job.
3. Token bucket — the fix, with an analogy
   Think of a prepaid coffee card that auto-recharges. The card holds max 5 stamps (capacity). Every 30 minutes, 1 stamp is added — but never beyond 5 (it caps). Each coffee costs 1 stamp. If you have stamps, drink; if not, wait.
   Two properties fall out naturally:

Bursts are allowed, but bounded. If you didn't buy coffee all morning, you saved up 5 stamps and can buy 5 coffees at once. That's good — real traffic is bursty, and a full bucket says "you've been quiet, you earned a burst." But you can never burst more than capacity.
The long-run rate is exactly the refill rate. No matter how clever you are, over an hour you can't consume more than 2 stamps/hour... err, whatever the refill rate is. No window boundaries exist, so no boundary exploit exists.

4. The lazy refill trick
   Naive implementation: a background thread that wakes up and adds tokens to every bucket. With 1 million clients that's a thread constantly scanning 1M buckets — almost all of them idle. Wasteful.
   The insight: you don't need to add tokens continuously, you only need the bucket to be correct at the moment someone asks. So store when you last calculated, and on each allow() call do the math retroactively:
   elapsed = now - lastRefillTime
   tokens = min(capacity, tokens + elapsed × refillRate)
   Example: bucket empty at t=0, refill 2/sec. Nobody calls for 1.5 seconds. At t=1.5 a request arrives → elapsed = 1.5s → add 1.5 × 2 = 3 tokens → 3 available, request takes 1, leaves 2. The bucket was "frozen" the whole time and cost zero CPU. This is the same "don't pay for idle" instinct as everything else you've learned — blocked threads cost nothing, idle buckets should too.
5. The codeCreated a file, read a fileCreated a file, read a fileRun it: java TokenBucketRateLimiter.java (Java 11+ runs single files directly). Expected output: requests 1–5 ALLOWED, 6–10 THROTTLED, then after the sleep, 11–14 ALLOWED (2 sec × 2/sec = 4 refilled) and 15 THROTTLED. If you see 11–14 allowed and 15 rejected, the refill math is provably working — 4 tokens, not 5, because the bucket was empty, not full, when the sleep started.
   Three details in the code that interviewers notice:

double tokens, not int. If a request arrives 0.3s after the last one, you've earned 0.6 of a token. With ints you'd round that to 0 every time, and a fast-polling client would refill slower than promised.
System.nanoTime(), not currentTimeMillis(). Wall-clock time can jump backwards (NTP sync, manual clock change). If now < lastRefill, elapsed goes negative and you'd subtract tokens. nanoTime is monotonic — it only moves forward.
New clients start with a full bucket (new Bucket(capacity, now)). Starting empty would throttle a user's very first request, which is almost never what you want.

6. The follow-ups, answered
   Why token bucket over fixed window? Two reasons. First, the boundary problem from section 2 — fixed window allows 2x the limit across a window edge; token bucket has no windows so no edge to exploit. Second, deliberate burst handling: capacity and rate are separate knobs. "Sustained 2/sec but bursts of 5 are fine" is exactly what real traffic needs, and fixed window can't express it.
   What breaks with 2 threads? Two things, and you should point at exact lines. (a) The if (tokens >= 1.0) { tokens -= 1.0 } block is check-then-act: thread A and thread B both read tokens = 1.0, both pass the check, both subtract → bucket goes to −1 and you admitted 2 requests with 1 token. Same shape as your credit double-spend. (b) HashMap itself corrupts under concurrent writes — two threads calling computeIfAbsent for new keys can mangle the internal structure. Both fixes are round 2.
   Why lazy refill over a scheduler thread? Cost and correctness. Cost: a scheduler must touch every bucket every tick — 1M idle clients means 1M pointless updates per second; lazy refill costs zero for idle clients. Correctness: a scheduler that ticks every 500ms gives you 500ms-granular refills; the lazy math is exact to the nanosecond. The only thing a scheduler "buys" you is evicting stale buckets — and you'd solve that with your problem #2 (LRU/TTL) instead, which is a nice connection: real rate limiters store buckets inside a bounded cache.
7. Where this lives in the real world
   Bucket4j is the standard Java library — its core is this exact class, hardened. Nginx limit_req is a token bucket. AWS API Gateway throttling: token bucket ("rate" = refill, "burst" = capacity). And your Redis version in problem #7 is this same idea where the bucket lives in Redis so all your pods share one count.