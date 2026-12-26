# testing-demo

Practice repository for Lab 7 of Applied DevOps: automated testing and the CI/CD pipeline.

`java-app/` contains **LendIt**, a small Spring Boot application that lends items to borrowers:

- An item can only be lent if it exists and is available.
- A borrower may have at most 3 active loans.
- A returned item becomes available again.
- Items kept for more than 14 days have a late fee of 0.50 per day, up to 10.00.
