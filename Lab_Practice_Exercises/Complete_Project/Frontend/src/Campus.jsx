import React from "react";
export default function Campus() {
  return (
    <svg aria-hidden="true" viewBox="0 0 700 420" className="campus">
      <defs>
        <pattern id="pane" width="37" height="52" patternUnits="userSpaceOnUse">
          <rect x="8" y="6" width="17" height="31" rx="8" fill="#293479" />
          <path d="M16 7v30M8 19h17" stroke="#8187cf" strokeWidth="2" />
        </pattern>
        <g id="wing">
          <path d="M0 229h227v142H0z" fill="#e58f63" />
          <path d="M0 221l32-35h187l14 35z" fill="#172458" />
          <path d="M0 221h234v10H0z" fill="#ffdda7" />
          <path d="M0 235h218v126H0z" fill="url(#pane)" />
          <path d="M0 302h221" stroke="#ffcd9b" strokeWidth="5" />
        </g>
        <g id="tree">
          <ellipse cy="-50" rx="28" ry="69" fill="#224c57" />
          <path d="M0 31v-99M0-28l-12-12M0-45l9-9" stroke="#96bd87" strokeWidth="3" fill="none" />
        </g>
      </defs>
      <circle cx="360" cy="206" r="183" fill="#ffcf86" />
      <path d="M0 264Q128 107 264 251T700 195V420H0Z" fill="#8887d9" />
      <path
        d="M75 128h142m308 16h105m-458-43h74"
        stroke="#b7b3f7"
        strokeWidth="7"
        strokeLinecap="round"
      />
      <path
        d="M480 65q11-6 19 6 7-15 19-11m-380 96q11-6 19 6 7-15 19-11"
        fill="none"
        stroke="#212858"
        strokeWidth="4"
      />
      <use href="#wing" x="36" />
      <use href="#wing" transform="translate(664 0) scale(-1 1)" />
      <path d="M286 185v-66h128v66" fill="#ffdbac" />
      <path d="M284 122a66 66 0 0 1 132 0zM350 17l7 46h-14Z" fill="#283668" />
      <path d="M310 121Q312 64 350 57Q390 66 390 121" fill="none" stroke="#6472ad" strokeWidth="5" />
      <circle cx="350" cy="148" r="20" fill="#fff5da" stroke="#263066" strokeWidth="4" />
      <path d="M350 134v15l10 4" stroke="#263066" fill="none" strokeWidth="3" />
      <path d="M220 213L350 169L480 213V376H220Z" fill="#c36e55" />
      <path d="M210 222L350 170L490 222Z" fill="#ffdfae" stroke="#ffebc1" strokeWidth="10" />
      <path d="M255 216L350 182L445 216Z" fill="#e39068" />
      <path d="M320 370v-68a30 30 0 0 1 60 0v68" fill="#242551" />
      {[235, 273, 409, 447].map((x) => (
        <g key={x}>
          <rect x={x} y="236" width="18" height="129" fill="#ffeabb" />
          <path d={"M" + (x - 5) + " 235h28m-28 127h28"} stroke="#ffde9d" strokeWidth="12" />
        </g>
      ))}
      <path d="M0 361h700v59H0Z" fill="#315a62" />
      <path d="M215 370h270l63 50H152Z" fill="#ffd8ad" />
      <path d="M204 379h292m-308 13h324m-344 16h364" stroke="#cf886b" strokeWidth="5" />
      {[40, 108, 168, 544, 607, 669].map((x, i) => (
        <use
          key={x}
          href="#tree"
          transform={"translate(" + x + " 347) scale(" + (1 + (i % 3) * 0.32) + ")"}
        />
      ))}
    </svg>
  );
}
