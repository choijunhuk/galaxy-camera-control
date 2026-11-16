#!/bin/bash
set -euo pipefail
umask 077

KEY=csc_pref_camera_forced_shuttersound_key
STATE_DIR="${GALAXY_CAMERA_STATE_DIR:-$HOME/Library/Application Support/GalaxyCameraControl}"
ADB_BIN="${ADB:-}"
SERIAL=""
LOCK=""
TEMP_DIR=""
INTERACTIVE=false

cleanup() {
    if [ -n "$LOCK" ]; then rmdir "$LOCK" 2>/dev/null || true; fi
    if [ -n "$TEMP_DIR" ]; then rm -rf "$TEMP_DIR"; fi
    if $INTERACTIVE; then read -r -p "Enter 키를 누르면 닫힙니다. " _ || true; fi
}
trap cleanup EXIT
trap 'exit 130' INT
trap 'exit 143' TERM

fail() { printf '\n오류: %s\n' "$*" >&2; exit 1; }

usage() {
    printf '%s\n' 'Galaxy Camera — Samsung 기본 카메라 촬영음 설정' \
        '사용법: bash "Galaxy Camera.command" [--serial SERIAL] [status|mute|restore]' \
        '인자 없이 실행하면 메뉴가 열립니다. Mac에서는 더블클릭해도 됩니다.' \
        '기본 카메라의 실제 촬영음은 기기에서 확인해야 합니다.'
}

prepare_adb() {
    if [ -n "$ADB_BIN" ]; then
        [ -x "$ADB_BIN" ] || fail "ADB 경로를 실행할 수 없습니다: $ADB_BIN"
    elif command -v adb >/dev/null 2>&1; then
        ADB_BIN="$(command -v adb)"
    elif [ -x "$HOME/Library/Android/sdk/platform-tools/adb" ]; then
        ADB_BIN="$HOME/Library/Android/sdk/platform-tools/adb"
    elif [ -x "$STATE_DIR/platform-tools/adb" ]; then
        ADB_BIN="$STATE_DIR/platform-tools/adb"
    else
        [ "$(uname -s)" = Darwin ] || fail 'Android Platform Tools의 adb를 설치하고 다시 실행하세요.'
        mkdir -p "$STATE_DIR"
        LOCK="$STATE_DIR/download.lock"
        mkdir "$LOCK" 2>/dev/null || { LOCK=""; fail '다른 창에서 ADB를 준비하고 있습니다.'; }
        TEMP_DIR="$(mktemp -d "$STATE_DIR/download.XXXXXX")"
        printf 'Google 공식 서버에서 Android Platform Tools를 받습니다.\n'
        curl --fail --location --proto '=https' --tlsv1.2 --connect-timeout 15 --max-time 180 \
            'https://dl.google.com/android/repository/platform-tools-latest-darwin.zip' \
            -o "$TEMP_DIR/platform-tools.zip" || fail 'ADB 다운로드에 실패했습니다. 인터넷 연결을 확인하세요.'
        unzip -q "$TEMP_DIR/platform-tools.zip" -d "$TEMP_DIR" || fail 'ADB 압축을 풀 수 없습니다.'
        [ -x "$TEMP_DIR/platform-tools/adb" ] || fail '다운로드에 실행 가능한 adb가 없습니다.'
        [ ! -e "$STATE_DIR/platform-tools" ] || fail "기존 ADB 폴더를 확인하세요: $STATE_DIR/platform-tools"
        mv "$TEMP_DIR/platform-tools" "$STATE_DIR/platform-tools"
        rmdir "$LOCK"; LOCK=""
        rm -rf "$TEMP_DIR"; TEMP_DIR=""
        ADB_BIN="$STATE_DIR/platform-tools/adb"
    fi
}

device() { "$ADB_BIN" -s "$SERIAL" "$@"; }
shell() { device shell "$@" | tr -d '\r'; }

select_device() {
    local devices count state
    devices="$("$ADB_BIN" devices)" || fail 'ADB에 연결할 수 없습니다.'
    if [ -z "$SERIAL" ]; then
        count="$(printf '%s\n' "$devices" | awk 'NR > 1 && NF >= 2 {n++} END {print n+0}')"
        [ "$count" -gt 0 ] || fail '휴대폰을 USB로 연결하고 개발자 옵션 → USB 디버깅을 켜세요. USB 사용을 제한하는 보안 설정이 있으면 휴대폰 안내를 확인하세요.'
        [ "$count" -eq 1 ] || fail '여러 기기가 연결되어 있습니다. 하나만 연결하거나 --serial SERIAL을 지정하세요.'
        SERIAL="$(printf '%s\n' "$devices" | awk 'NR > 1 && NF >= 2 {print $1}')"
    fi
    [[ "$SERIAL" =~ ^[a-zA-Z0-9._:-]+$ ]] || fail '올바르지 않은 기기 식별자입니다.'
    state="$(printf '%s\n' "$devices" | awk -v serial="$SERIAL" '$1 == serial {print $2}')"
    case "$state" in
        device) ;;
        unauthorized) fail '휴대폰 잠금을 해제하고 USB 디버깅 허용 창에서 이 컴퓨터를 허용하세요.' ;;
        offline) fail '기기가 오프라인입니다. USB 연결을 다시 확인하세요.' ;;
        *) fail '지정한 기기를 찾을 수 없거나 사용할 수 없습니다.' ;;
    esac
    local manufacturer
    manufacturer="$(shell getprop ro.product.manufacturer)" || fail '기기 제조사를 읽을 수 없습니다.'
    [ "$(printf '%s' "$manufacturer" | tr '[:upper:]' '[:lower:]')" = samsung ] || fail 'Samsung Galaxy 기기만 지원합니다.'
    ANDROID_USER="$(shell am get-current-user)" || fail '현재 Android 사용자를 읽을 수 없습니다.'
    [[ "$ANDROID_USER" =~ ^[0-9]+$ ]] || fail '현재 Android 사용자 응답이 올바르지 않습니다.'
    # Hex encoding keeps each device/user backup distinct without using identifiers as paths.
    local identity
    identity="$(printf '%s:%s' "$SERIAL" "$ANDROID_USER" | od -An -tx1 | tr -d ' \n')"
    BACKUP="$STATE_DIR/backups/$identity"
}

read_value() {
    local value
    value="$(shell settings --user "$ANDROID_USER" get system "$KEY")" || fail '설정을 읽을 수 없습니다.'
    case "$value" in 0|1|null) printf '%s' "$value" ;; *) fail "예상하지 못한 설정 응답입니다: $value" ;; esac
}

show_status() {
    local model android value
    model="$(shell getprop ro.product.model)" || fail '기종을 읽을 수 없습니다.'
    android="$(shell getprop ro.build.version.release)" || fail 'Android 버전을 읽을 수 없습니다.'
    value="$(read_value)" || exit 1
    printf '\n기기: %s / Android %s / 사용자 %s\n' "$model" "$android" "$ANDROID_USER"
    case "$value" in
        0) printf '설정: 무음 요청값(0) — 실제 촬영음은 아직 확인하지 않았습니다.\n' ;;
        1) printf '설정: 촬영음 강제값(1)\n' ;;
        null) printf '설정: 기존 키 없음 — 이 펌웨어의 호환 여부는 확인이 필요합니다.\n' ;;
    esac
    if [ -f "$BACKUP" ]; then printf '원래 설정 백업이 있습니다.\n'; fi
}

acquire_lock() {
    mkdir -p "$STATE_DIR/backups"
    LOCK="$BACKUP.lock"
    mkdir "$LOCK" 2>/dev/null || { LOCK=""; fail '다른 창에서 이 기기를 변경하고 있습니다.'; }
}

apply_mute() {
    acquire_lock
    local original actual
    original="$(read_value)" || exit 1
    if [ ! -e "$BACKUP" ]; then
        printf '%s\n' "$original" > "$BACKUP.tmp"
        mv "$BACKUP.tmp" "$BACKUP"
    else
        case "$(cat "$BACKUP")" in 0|1|null) ;; *) fail '백업이 올바르지 않습니다. 기기 설정은 바꾸지 않았습니다.' ;; esac
    fi
    shell settings --user "$ANDROID_USER" put system "$KEY" 0 >/dev/null || fail '설정 적용이 거부되었습니다. 원래 값 백업은 유지합니다.'
    actual="$(read_value)" || exit 1
    [ "$actual" = 0 ] || fail '설정값이 유지되지 않습니다. 이 펌웨어에서는 적용이 차단될 수 있습니다. 백업은 유지합니다.'
    printf '\n설정값 0 적용 및 다시 읽기 확인 완료.\n'
    printf '%s\n' '휴대폰을 진동 또는 무음 모드로 바꾸고 기본 카메라를 다시 열어 촬영음을 확인하세요.' \
        '소리가 계속 나면 이 펌웨어에서 지원되지 않을 수 있습니다. 실제 무음 성공은 아직 확인되지 않았습니다.' \
        '재부팅이나 업데이트 뒤에는 값이 돌아올 수 있습니다. 상태를 다시 확인하세요.'
}

restore() {
    acquire_lock
    [ -f "$BACKUP" ] || fail '이 기기/사용자의 백업이 없습니다. 임의의 값으로 덮어쓰지 않습니다.'
    local original actual
    original="$(cat "$BACKUP")"
    case "$original" in
        null) shell settings --user "$ANDROID_USER" delete system "$KEY" >/dev/null || fail '원래 상태 복원에 실패했습니다. 백업은 유지합니다.' ;;
        0|1) shell settings --user "$ANDROID_USER" put system "$KEY" "$original" >/dev/null || fail '원래 값 복원에 실패했습니다. 백업은 유지합니다.' ;;
        *) fail '백업이 올바르지 않습니다. 기기 설정은 바꾸지 않았습니다.' ;;
    esac
    actual="$(read_value)" || exit 1
    [ "$actual" = "$original" ] || fail '복원값이 일치하지 않습니다. 백업은 유지합니다.'
    rm "$BACKUP"
    printf '\n원래 설정으로 복원하고 다시 읽기를 확인했습니다. 카메라를 다시 열어 확인하세요.\n'
}

main() {
    local action="" choice
    while [ "$#" -gt 0 ]; do
        case "$1" in
            --serial) [ "$#" -ge 2 ] || fail '--serial 뒤에 기기 식별자가 필요합니다.'; SERIAL="$2"; shift 2 ;;
            --help|-h) usage; return ;;
            status|mute|restore) [ -z "$action" ] || fail '작업을 하나만 지정하세요.'; action="$1"; shift ;;
            *) fail "알 수 없는 인자: $1" ;;
        esac
    done
    if [ -z "$action" ]; then
        INTERACTIVE=true
        printf '%s\n' 'Galaxy Camera — S23 Ultra 기본 카메라 촬영음' \
            '휴대폰을 USB로 연결하고 USB 디버깅을 허용하세요.'
    fi
    prepare_adb
    select_device
    show_status
    if $INTERACTIVE; then
        printf '\n1) 무음 설정 적용\n2) 원래 설정 복원\n3) 상태만 확인하고 종료\n'
        read -r -p '번호: ' choice || return
        case "$choice" in 1) action=mute ;; 2) action=restore ;; 3) action=status ;; *) fail '1, 2, 3 중 하나를 선택하세요.' ;; esac
    fi
    case "$action" in mute) apply_mute ;; restore) restore ;; status) ;; esac
}

if [ "${BASH_SOURCE[0]}" = "$0" ]; then main "$@"; fi
