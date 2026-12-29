package io.github.steaf23.bingoreloaded.data.core.node;

import java.util.Arrays;
import java.util.function.Supplier;
import org.jetbrains.annotations.Nullable;

public class NodeLikeData {
    public static <T extends NodeLikeData.Node> void setNested(
        NodeLikeData.NodeBranch<T> root, String key, T value, Supplier<NodeLikeData.NodeBranch<T>> subNodeSupplier
    ) {
        String[] fullPath = Arrays.stream(key.split("\\.")).filter(s -> !s.isEmpty()).toList().toArray(new String[0]);
        if (fullPath.length != 0) {
            if (fullPath.length == 1) {
                root.putData(fullPath[0], value);
            } else {
                NodeLikeData.NodeBranch<T> subNode;
                if (root.getData(fullPath[0]) instanceof NodeLikeData.NodeBranch<?> branch) {
                    subNode = (NodeLikeData.NodeBranch<T>)branch;
                } else {
                    subNode = subNodeSupplier.get();
                    root.putData(fullPath[0], (T)subNode);
                }

                setNested(subNode, key.substring(fullPath[0].length() + 1), value, subNodeSupplier);
            }
        }
    }

    @Nullable
    public static <T extends NodeLikeData.Node> T getNested(NodeLikeData.NodeBranch<T> root, String key) {
        String[] fullPath = Arrays.stream(key.split("\\.")).filter(s -> !s.isEmpty()).toList().toArray(new String[0]);
        if (fullPath.length == 0) {
            return null;
        } else if (fullPath.length == 1) {
            return root.getData(fullPath[0]);
        } else {
            return root.getData(fullPath[0]) instanceof NodeLikeData.NodeBranch<?> branch
                ? getNested((NodeLikeData.NodeBranch<T>)branch, key.substring(fullPath[0].length() + 1))
                : null;
        }
    }

    public static <T extends NodeLikeData.Node> void removeNested(NodeLikeData.NodeBranch<T> root, String key) {
        String[] fullPath = Arrays.stream(key.split("\\.")).filter(s -> !s.isEmpty()).toList().toArray(new String[0]);
        if (fullPath.length != 0) {
            if (fullPath.length == 1) {
                root.removeData(fullPath[0]);
            } else {
                if (root.getData(fullPath[0]) instanceof NodeLikeData.NodeBranch<?> branch) {
                    removeNested(branch, key.substring(fullPath[0].length() + 1));
                } else {
                    root.removeData(fullPath[0]);
                }
            }
        }
    }

    public static <T extends NodeLikeData.Node> boolean containsFullPath(NodeLikeData.NodeBranch<T> root, String key) {
        String[] fullPath = Arrays.stream(key.split("\\.")).filter(s -> !s.isEmpty()).toList().toArray(new String[0]);
        if (fullPath.length == 0) {
            return false;
        } else if (fullPath.length == 1) {
            return root.contains(fullPath[0]);
        } else {
            return root.getData(fullPath[0]) instanceof NodeLikeData.NodeBranch<?> branch
                ? containsFullPath(branch, key.substring(fullPath[0].length() + 1))
                : false;
        }
    }

    public interface Node {
    }

    public interface NodeBranch<T extends NodeLikeData.Node> extends NodeLikeData.Node {
        @Nullable
        T getData(String var1);

        void putData(String var1, @Nullable T var2);

        void removeData(String var1);

        boolean contains(String var1);

        boolean isEmpty();
    }
}
