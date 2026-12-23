package me.yuge.nonmem.parser;

import com.intellij.lexer.FlexLexer;
import com.intellij.psi.tree.IElementType;

import static com.intellij.psi.TokenType.BAD_CHARACTER;
import static com.intellij.psi.TokenType.WHITE_SPACE;
import static me.yuge.nonmem.psi.NonmemTypes.*;

%%

%{
  public _NonmemLexer() {
    this((java.io.Reader)null);
  }
%}

%public
%class _NonmemLexer
%implements FlexLexer
%function advance
%type IElementType
%unicode

WHITE_SPACE=\s+
COMMENT=;.*
NUMBER=([0-9]+(\.[0-9]*)?|\.[0-9]+)([EeDd][+-]?[0-9]+)?
// Fortran logical operators, any case: .EQ. .and. ...
LOGIC_OP=\.([Ee][Qq][Nn]?|[Nn][Ee][Nn]?|[Ll][TtEe]|[Gg][TtEe]|[Aa][Nn][Dd]|[Oo][Rr]|[Nn][Oo][Tt])\.
COMPARE_OP=<=|>=|==|"/"=|<|>
// Fortran output format of $TABLE, e.g. s1PE11.4, ,F10.3, tES12.4 (always floating point, so variable
// names such as I1 are never mistaken for a format).
TABLE_FORMAT=(,|s|space|t|tab)(F[0-9]+\.[0-9]+|G[0-9]+\.[0-9]+|(([0-9]+P)?E|ES|EN)[0-9]+\.[0-9]+(E[0-9]+)?)
// '"' in column 1: verbatim Fortran code passed through by NM-TRAN.
VERBATIM=\"[^\r\n]*
// '&' at the end of a line continues the statement on the next line.
// The line break itself stays in the following whitespace (so the formatter can indent the next line).
LINE_CONTINUATION=&[ \t]*(;[^\r\n]*)?
ID=[A-Za-z_][a-zA-Z_0-9]*
// Quoted strings never span lines (a line starting with '"' is VERBATIM).
STRING=('[^';\r\n]*')|(\"[^\";\r\n]*\")
// Fallback for any other run of characters, e.g. '@' / '#' in IGNORE=, or parts of a path.
TEXT=[^\s;=+\-*/,()$.<>'\"]+

%%
<YYINITIAL> {
  {WHITE_SPACE}        { return WHITE_SPACE; }

  "="                  { return OP_ASSIGN; }
  "+"                  { return OP_PLUS; }
  "-"                  { return OP_MINUS; }
  "*"                  { return OP_MUL; }
  "**"                 { return OP_POWER; }
  "/"                  { return OP_QUOTIENT; }
  ","                  { return COMMA; }
  "("                  { return LEFT_PAREN; }
  ")"                  { return RIGHT_PAREN; }
  "$"                  { return DOLLAR; }
  "."                  { return DOT; }

  {COMMENT}            { return COMMENT; }
  ^{VERBATIM}          { return VERBATIM; }
  {LINE_CONTINUATION} / [\r\n] { return LINE_CONTINUATION; }
  // "1.AND." must be NUMBER "1" + LOGIC_OP ".AND.", not NUMBER "1." + ID "AND" + DOT.
  [0-9]+ / {LOGIC_OP}  { return NUMBER; }
  {NUMBER}             { return NUMBER; }
  {LOGIC_OP}           { return LOGIC_OP; }
  {COMPARE_OP}         { return COMPARE_OP; }
  {TABLE_FORMAT}       { return TABLE_FORMAT; }
  {ID}                 { return ID; }
  {STRING}             { return STRING; }
  {TEXT}               { return STRING; }

}

[^] { return BAD_CHARACTER; }
