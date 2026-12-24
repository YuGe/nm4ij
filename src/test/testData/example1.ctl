;; One-compartment model, first-order absorption (synthetic example)
$PROBLEM Example 1: oral one-compartment model
$INPUT ID TIME AMT DV MDV EVID CMT WT AGE SEX
       CRCL OCC=DROP
$DATA example1.csv IGNORE=@ ACCEPT=(TIME.LE.168)
$SUBROUTINES ADVAN2 TRANS2

$PK
; covariate model
TVCL = THETA(1)*(WT/70)**0.75*(CRCL/100)**THETA(5)
TVV  = THETA(2)*(WT/70)
IF (SEX .EQ. 1) TVV = TVV*THETA(6)
TVKA = THETA(3)

CL = TVCL*EXP(ETA(1))
V  = TVV*EXP(ETA(2))
KA = TVKA*EXP(ETA(3))
S2 = V/1000

$ERROR
IPRED = F
W = SQRT(THETA(4)**2 + (SIGMA_P*IPRED)**2)
IF (W .EQ. 0) W = 1
IRES  = DV - IPRED
IWRES = IRES/W
Y = IPRED + W*EPS(1)

$THETA
(0, 5)          ; CL (L/h)
(0, 50)         ; V (L)
(0, 1.2)        ; KA (1/h)
(0, 0.1)        ; additive error
(-2, 0.5, 2)    ; CRCL on CL
(0, 1, 3)       ; SEX on V

$OMEGA 0.09     ; IIV CL
$OMEGA 0.04     ; IIV V
$OMEGA 0.25     ; IIV KA
$SIGMA 1 FIX

$ESTIMATION METHOD=1 INTER MAXEVAL=9999 PRINT=5 NOABORT
$COVARIANCE PRINT=E
$TABLE ID TIME DV IPRED CWRES IWRES
       NOPRINT ONEHEADER FILE=sdtab1
$TABLE ID CL V KA ETA1 ETA2 ETA3 FIRSTONLY NOPRINT NOAPPEND FILE=patab1
