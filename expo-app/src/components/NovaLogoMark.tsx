import React from 'react';
import Svg, { Path, Rect } from 'react-native-svg';

export function NovaLogoMark({ size = 34 }: { size?: number }) {
  return (
    <Svg width={size} height={size} viewBox="0 0 40 40" fill="none">
      <Rect width={40} height={40} rx={11} fill="#073022" />
      <Rect
        x={0.75}
        y={0.75}
        width={38.5}
        height={38.5}
        rx={10.25}
        stroke="#E8C97E"
        strokeOpacity={0.45}
        strokeWidth={1.5}
      />
      <Path
        d="M12 29V11L28 29V11"
        stroke="#E8F7F1"
        strokeWidth={3.2}
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      <Path
        d="M28 11L24 15"
        stroke="#E8C97E"
        strokeWidth={2.5}
        strokeLinecap="round"
      />
    </Svg>
  );
}
