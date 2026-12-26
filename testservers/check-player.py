import io
import select
import socket
import struct
import sys
import time
import uuid


def varint(value):
    return bytes([value]) if value < 128 else bytes([128 | (value & 127)]) + varint(value >> 7)


def number(stream):
    result = 0
    for shift in range(0, 35, 7):
        byte = stream.read(1)
        if not byte:
            raise EOFError("Server closed the test connection")
        result |= (byte[0] & 127) << shift
        if byte[0] < 128:
            return result
    raise ValueError("Invalid packet length")


def string(value):
    data = value.encode("utf-8")
    return varint(len(data)) + data


def check(version, port, username, stage):
    protocol = {"26.4": 778, "26.4.1": 779}[version]
    phase = "login"
    replies = {
        "configuration": {4: 4, 5: 5},
        "play": {46: 28, 63: 45}
    }
    disconnect = {"login": 0, "configuration": 2, "play": 33}

    def send(packet, data=b""):
        body = varint(packet) + data
        connection.sendall(varint(len(body)) + body)

    def receive(seconds, expected=None, text=b""):
        nonlocal phase
        end = time.monotonic() + seconds
        while time.monotonic() < end:
            if not select.select([connection], [], [], 0.1)[0]:
                continue
            length = number(stream)
            if not 0 < length < 2 ** 21:
                raise ValueError("Invalid frame")
            frame = bytearray()
            while len(frame) < length:
                part = stream.read(length - len(frame))
                if not part:
                    raise EOFError("Incomplete frame")
                frame.extend(part)
            packet = io.BytesIO(frame)
            kind = number(packet)
            data = packet.read()
            if kind == disconnect[phase]:
                raise RuntimeError(f"Disconnected during {phase}: {data[:160]!r}")
            if kind in replies.get(phase, {}):
                send(replies[phase][kind], data)
            if phase == "login":
                if kind == 4:
                    send(2, varint(number(io.BytesIO(data))) + b"\0")
                elif kind == 6:
                    send(5)
                elif kind == 2:
                    send(3)
                    phase = "configuration"
                    send(2, string("minecraft:brand") + string("vanilla"))
                    send(0, string("en_us") + bytes([4, 0, 1, 127, 1, 0, 1, 0]))
            elif phase == "configuration":
                if kind == 15:
                    send(7, varint(0))
                elif kind == 3:
                    send(3)
                    phase = "play"
            else:
                if kind == 74:
                    offset = len(varint(number(io.BytesIO(data))))
                    send(0, data[:offset + 24] + data[offset + 48:offset + 56])
                elif kind == 12:
                    send(11, struct.pack(">f", 5))
                if kind == expected and text in data:
                    return True
        return False

    with socket.create_connection(("127.0.0.1", port), timeout=10) as connection, connection.makefile("rb", buffering=0) as stream:
        send(0, varint(protocol) + string("127.0.0.1") + struct.pack(">H", port) + varint(2))
        send(0, string(username) + uuid.uuid4().bytes)
        if not receive(20, 74):
            raise TimeoutError("No initial player position")
        send(44)
        if stage == "return":
            if not receive(7, 126, b"TPS"):
                raise AssertionError("Saved tab display missing after the AFK player expired")
            send(7, string("tabtps"))
            if not receive(6, 144, b"open general"):
                raise AssertionError("Settings menu missing after reconnect")
            return
        receive(0.5)
        send(7, string("tabtps gui"))
        if receive(1, 144):
            raise AssertionError("Guest opened the settings dialog")
        print("op", username, flush=True)
        receive(1)
        for command, packet, text in (
            ("ping TabTPSMissing", 125, b"No players found"),
            ("tabtps", 144, b"open general"),
            ("tabtps toggle tab", 126, b"TPS"),
        ):
            send(7, string(command))
            if not receive(6, packet, text):
                raise AssertionError(f"No expected response for /{command}")
        if stage == "afk":
            send(7, string("unplug 1"))
            try:
                receive(8)
            except RuntimeError as err:
                if "AFK" not in str(err):
                    raise
            else:
                raise AssertionError("Unplugged AFK did not switch to a fake player")


if __name__ == "__main__":
    name = "TabTest" + uuid.uuid4().hex[:8]
    afk = sys.argv[3:] == ["--afk"]
    try:
        check(sys.argv[1], int(sys.argv[2]), name, "afk" if afk else "normal")
        if afk:
            time.sleep(68)
            check(sys.argv[1], int(sys.argv[2]), name, "return")
    finally:
        print("deop", name, flush=True)
