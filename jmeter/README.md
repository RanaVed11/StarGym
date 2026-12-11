# Load testing (JMeter)

`stargym-load-test.jmx` hits the public endpoints. Run with 10, 50, 100, 250, 500, 1000 users:

    jmeter -n -t stargym-load-test.jmx -JUSERS=50 -l results-50.jtl -e -o report-50

Authenticated flows (dashboard, search, check-in, payment, reports) need a JWT: sign in once
(OTP_DEV_ECHO=true returns the code), then add an HTTP Header Manager with `Authorization: Bearer <token>`.

No results are included. Measure on your own machine and write down average, P90/P95/P99, throughput and error rate.
Do not claim capacity you have not measured.
