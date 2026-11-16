#!/bin/bash
set -euo pipefail
script_dir="$(cd "$(dirname "$0")" && pwd)"
if [ -f "$script_dir/adb-functions.sh" ]; then
    # shellcheck source="Galaxy Camera.command"
    source "$script_dir/adb-functions.sh"
else
    # shellcheck source="Galaxy Camera.command"
    source "$script_dir/Galaxy Camera.command"
fi
INTERACTIVE=true
apk="$script_dir/Galaxy-Camera.apk"
[ -f "$apk" ] || fail '같은 폴더에 Galaxy-Camera.apk가 있어야 합니다. 설치용 ZIP을 다시 압축 해제하세요.'
printf '%s\n' '갤럭시 촬영음 APK 설치' \
    '휴대폰의 USB 디버깅을 켜고 Mac에 연결한 뒤 휴대폰에서 이 컴퓨터를 허용하세요.' \
    '구형 대상 SDK의 호환 앱을 설치합니다. 촬영음 제어는 설치 후 휴대폰 앱에서 합니다.'
prepare_adb
select_device
sdk="$(shell getprop ro.build.version.sdk)" || fail 'Android 버전을 읽을 수 없습니다.'
[[ "$sdk" =~ ^[0-9]+$ ]] || fail 'Android 버전 응답이 올바르지 않습니다.'
if [ "$sdk" -ge 34 ]; then
    device install -r --user "$ANDROID_USER" --bypass-low-target-sdk-block "$apk" || fail 'APK 설치에 실패했습니다. 휴대폰의 설치/보안 정책 안내를 확인하세요.'
else
    device install -r --user "$ANDROID_USER" "$apk" || fail 'APK 설치에 실패했습니다.'
fi
printf '\n설치 완료. 휴대폰에서 ‘갤럭시 촬영음’을 열어 시스템 설정 변경을 허용하세요.\n'
shell am start -n kr.choijunhuk.galaxycamera/.MainActivity || printf '휴대폰에서 앱 아이콘을 직접 눌러 주세요.\n'
