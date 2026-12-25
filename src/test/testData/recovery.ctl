$PROBLEM error recovery
$PK
CL = THETA(1) +
V = THETA(2)
X =
IF (CL .GT. 1) THEN
  Y = 1
$ERROR
IPRED = F
Y = F + EPS(1)
