package com.github.karmadeb.locklogin.neo.common.struct;

import com.google.errorprone.annotations.ThreadSafe;
import org.jetbrains.annotations.Contract;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.stream.Stream;

@ThreadSafe
public final class SortedDuplexMap<K, V> {

	private static final class Node<K, V> {

		final K key;
		V value;
		Node<K, V> prev;
		Node<K, V> next;

		@Contract("null, _ -> fail; _, null -> fail")
		public Node(final K key, final V value) {
			this.key = Objects.requireNonNull(key);
			this.value = Objects.requireNonNull(value);
		}
	}

	private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();
	private final ReentrantReadWriteLock.ReadLock readLock = lock.readLock();
	private final ReentrantReadWriteLock.WriteLock writeLock = lock.writeLock();

	private final Map<K, Node<K, V>> map = new LinkedHashMap<>();
	private Node<K, V> head = null;
	private Node<K, V> tail = null;

	public boolean contains(final K key) {
		if (key == null) {
			return false;
		}

		readLock.lock();
		try {
			return this.map.containsKey(key);
		} finally {
			readLock.unlock();
		}
	}

	@Contract("null, _, _ -> fail; _, null, _ -> fail; _, _, null -> fail")
	public void insertBefore(final K targetKey, final K newKey, final V newValue) {
		Objects.requireNonNull(targetKey);
		Objects.requireNonNull(newKey);
		Objects.requireNonNull(newValue);

		writeLock.lock();
		try {
			Node<K, V> targetNode = map.get(targetKey);
			if (targetNode == null) {
				putLocked(newKey, newValue);
				return;
			}

			if (targetKey.equals(newKey)) {
				targetNode.value = newValue;
				return;
			}

			Node<K, V> existingNewNode = map.get(newKey);
			if (existingNewNode != null) {
				unlinkLocked(existingNewNode);
				existingNewNode.value = newValue;
				linkBeforeLocked(targetNode, existingNewNode);
				return;
			}

			Node<K, V> newNode = new Node<>(newKey, newValue);
			linkBeforeLocked(targetNode, newNode);
			map.put(newKey, newNode);
		} finally {
			writeLock.unlock();
		}
	}

	@Contract("null, _ -> fail; _, null -> fail")
	public void put(final K key, final V value) {
		Objects.requireNonNull(key);
		Objects.requireNonNull(value);

		writeLock.lock();
		try {
			putLocked(key, value);
		} finally {
			writeLock.unlock();
		}
	}

	@Contract("null -> fail")
	public V get(final K key) {
		Objects.requireNonNull(key);

		readLock.lock();
		try {
			Node<K, V> node = map.get(key);
			return node == null ? null : node.value;
		} finally {
			readLock.unlock();
		}
	}

	public Walker<V> navigate() {
		readLock.lock();
		try {
			if (head == null) {
				return null;
			}

			Walker<V> walker = null;
			Node<K, V> current = tail;
			while (current != null) {
				walker = new Walker<>(current.value, walker);
				current = current.prev;
			}

			return walker;
		} finally {
			readLock.unlock();
		}
	}

	public Stream<K> keys() {
		List<K> snapshot;
		readLock.lock();
		try {
			snapshot = new ArrayList<>(this.map.keySet());
		} finally {
			readLock.unlock();
		}
		return snapshot.stream();
	}

	public Stream<V> values() {
		List<V> snapshot;
		readLock.lock();
		try {
			snapshot = new ArrayList<>(this.map.size());
			for (Node<K, V> node : this.map.values()) {
				snapshot.add(node.value);
			}
		} finally {
			readLock.unlock();
		}
		return snapshot.stream();
	}

	private void putLocked(final K key, final V value) {
		if (map.containsKey(key)) {
			map.get(key).value = value;
			return;
		}
		Node<K, V> newNode = new Node<>(key, value);
		if (head == null) {
			head = tail = newNode;
		} else {
			tail.next = newNode;
			newNode.prev = tail;
			tail = newNode;
		}
		map.put(key, newNode);
	}

	private void linkBeforeLocked(final Node<K, V> targetNode, final Node<K, V> node) {
		node.next = targetNode;
		node.prev = targetNode.prev;

		if (targetNode.prev == null) {
			head = node;
		} else {
			targetNode.prev.next = node;
		}
		targetNode.prev = node;
	}

	private void unlinkLocked(final Node<K, V> node) {
		if (node.prev == null) {
			head = node.next;
		} else {
			node.prev.next = node.next;
		}

		if (node.next == null) {
			tail = node.prev;
		} else {
			node.next.prev = node.prev;
		}

		node.prev = null;
		node.next = null;
	}

	public record Walker<V>(V from, Walker<V> to) {}
}