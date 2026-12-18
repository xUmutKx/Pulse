/*
 * pulse-cmd: runs one of the commands that Pulse's terminal answers itself (neofetch, pkg, adb, termux-*, shizuku ...)
 * from inside a real shell. It is installed as libpulse_cmd.so (the app's native library folder is the one place an app
 * may run programs from) and called by the small scripts in the terminal's bin folder.
 *
 * It connects to the terminal's own socket (abstract name in PULSE_SOCK), sends PULSE_TOKEN, the folder, the terminal's
 * size and the arguments, then copies what Pulse sends back to stdout / stderr and exits with the code Pulse gives.
 * When Pulse asks for it ('i'), what is typed is passed on too (the Shizuku shell is relayed this way).
 *
 * Frames from Pulse: one type byte, four length bytes (big endian), the data.
 *   'o' stdout   'e' stderr   'i' start sending stdin   'x' exit (one byte: the code)
 */
#include <errno.h>
#include <poll.h>
#include <stddef.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/ioctl.h>
#include <sys/socket.h>
#include <sys/un.h>
#include <termios.h>
#include <unistd.h>

static int write_all(int fd, const void* buf, size_t n)
{
    const char* p = buf;
    while (n > 0) {
        ssize_t w = write(fd, p, n);
        if (w < 0) { if (errno == EINTR) continue; return -1; }
        p += w; n -= (size_t) w;
    }
    return 0;
}

static int read_all(int fd, void* buf, size_t n)
{
    char* p = buf;
    while (n > 0) {
        ssize_t r = read(fd, p, n);
        if (r < 0) { if (errno == EINTR) continue; return -1; }
        if (r == 0) return -1;
        p += r; n -= (size_t) r;
    }
    return 0;
}

static int put_str(int fd, const char* s) { return write_all(fd, s, strlen(s) + 1); }

int main(int argc, char** argv)
{
    const char* name = getenv("PULSE_SOCK");
    const char* token = getenv("PULSE_TOKEN");
    if (name == NULL || token == NULL || argc < 2) {
        fprintf(stderr, "pulse-cmd: only works inside Pulse's terminal\n");
        return 127;
    }
    int s = socket(AF_UNIX, SOCK_STREAM | SOCK_CLOEXEC, 0);
    if (s < 0) { perror("pulse-cmd: socket"); return 127; }
    struct sockaddr_un addr;
    memset(&addr, 0, sizeof(addr));
    addr.sun_family = AF_UNIX;
    size_t len = strlen(name);
    if (len > sizeof(addr.sun_path) - 2) len = sizeof(addr.sun_path) - 2;
    memcpy(addr.sun_path + 1, name, len);   /* abstract name: a leading zero byte */
    if (connect(s, (struct sockaddr*) &addr, (socklen_t) (offsetof(struct sockaddr_un, sun_path) + 1 + len)) < 0) {
        fprintf(stderr, "pulse-cmd: Pulse's terminal is not running\n");
        return 127;
    }

    char cwd[4096];
    if (getcwd(cwd, sizeof(cwd)) == NULL) strcpy(cwd, "/");
    struct winsize ws;
    memset(&ws, 0, sizeof(ws));
    int tty = isatty(STDOUT_FILENO);
    if (ioctl(STDOUT_FILENO, TIOCGWINSZ, &ws) != 0) ioctl(STDIN_FILENO, TIOCGWINSZ, &ws);
    char cols[16], rows[16], ttys[4], count[16];
    snprintf(cols, sizeof(cols), "%d", ws.ws_col);
    snprintf(rows, sizeof(rows), "%d", ws.ws_row);
    snprintf(ttys, sizeof(ttys), "%d", tty ? 1 : 0);
    snprintf(count, sizeof(count), "%d", argc - 1);

    if (write_all(s, "PCMD1\n", 6) || put_str(s, token) || put_str(s, cwd) || put_str(s, cols) || put_str(s, rows) || put_str(s, ttys) || put_str(s, count)) {
        fprintf(stderr, "pulse-cmd: lost Pulse\n");
        return 127;
    }
    for (int i = 1; i < argc; i++) if (put_str(s, argv[i])) { fprintf(stderr, "pulse-cmd: lost Pulse\n"); return 127; }

    int forward = 0;
    char buf[8192];
    for (;;) {
        struct pollfd fds[2];
        fds[0].fd = s; fds[0].events = POLLIN; fds[0].revents = 0;
        fds[1].fd = STDIN_FILENO; fds[1].events = POLLIN; fds[1].revents = 0;
        int n = poll(fds, forward ? 2 : 1, -1);
        if (n < 0) { if (errno == EINTR) continue; break; }
        if (forward && (fds[1].revents & (POLLIN | POLLHUP))) {
            ssize_t r = read(STDIN_FILENO, buf, sizeof(buf));
            if (r <= 0) { shutdown(s, SHUT_WR); forward = 0; }
            else if (write_all(s, buf, (size_t) r)) break;
        }
        if (fds[0].revents & (POLLIN | POLLHUP | POLLERR)) {
            unsigned char head[5];
            if (read_all(s, head, 5)) break;
            size_t flen = ((size_t) head[1] << 24) | ((size_t) head[2] << 16) | ((size_t) head[3] << 8) | head[4];
            if (head[0] == 'x') {
                unsigned char code = 0;
                if (flen > 0 && read_all(s, &code, 1)) return 1;
                return code;
            }
            while (flen > 0) {
                size_t part = flen > sizeof(buf) ? sizeof(buf) : flen;
                if (read_all(s, buf, part)) return 1;
                if (head[0] == 'o') write_all(STDOUT_FILENO, buf, part);
                else if (head[0] == 'e') write_all(STDERR_FILENO, buf, part);
                flen -= part;
            }
            if (head[0] == 'i') forward = 1;
        }
    }
    return 1;
}
