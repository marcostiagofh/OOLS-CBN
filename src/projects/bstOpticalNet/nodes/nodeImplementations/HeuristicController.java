package projects.bstOpticalNet.nodes.nodeImplementations;

import java.awt.Graphics;
import java.util.Set;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Stack;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.AbstractMap;
import java.util.ArrayDeque;
import java.util.PriorityQueue;

import projects.bstOpticalNet.nodes.infrastructureImplementations.InputNode;
import projects.bstOpticalNet.nodes.infrastructureImplementations.LoggerLayer;
import projects.bstOpticalNet.nodes.infrastructureImplementations.OutputNode;
import projects.bstOpticalNet.nodes.messages.HasMessage;
import projects.bstOpticalNet.nodes.messages.NewMessage;
import projects.bstOpticalNet.nodes.messages.OpticalNetMessage;
import projects.bstOpticalNet.nodes.messages.RoutingInfoMessage;
import projects.bstOpticalNet.nodes.models.Edge;
import projects.bstOpticalNet.nodes.models.Pair;
import projects.bstOpticalNet.nodes.models.Rotation;
import projects.bstOpticalNet.nodes.models.Direction;
import projects.bstOpticalNet.nodes.models.InfraNode;
import projects.bstOpticalNet.nodes.models.AvailablePorts;
import sinalgo.gui.transformation.PositionTransformation;
import sinalgo.nodes.messages.Inbox;
import sinalgo.nodes.messages.Message;
import sinalgo.tools.Tools;

/**
 * The NetworkController is the abstract class of the controller node that will act
 * as the intelligence of our algorithm. It initializes the simulation switches, inputNodes and
 * outputNodes. It has the rotations implementations as well as their alteration methods.
 */
public abstract class HeuristicController extends LoggerLayer {
    protected boolean seq = true;

    /* Attributes */
    private ArrayList<Boolean> usedNodes;
    protected PriorityQueue<HasMessage> nodesWithMsg = new PriorityQueue<HasMessage>();
    protected PriorityQueue<RoutingInfoMessage> routingNodes = new PriorityQueue<RoutingInfoMessage>();
    protected Stack<Edge> rmvEdges = new Stack<Edge>();
    protected Stack<Edge> swapEdges = new Stack<Edge>();
    protected Stack<Edge> doubleSwapEdges = new Stack<Edge>();
    protected Deque<Edge> addEdges = new ArrayDeque<Edge>();
    protected ArrayList<Edge> assertAlterations = new ArrayList<Edge>();

    protected ArrayList<InfraNode> tree;
    protected ArrayList<NetworkNode> netNodes;
    protected ArrayList<ArrayList<NetworkSwitch>> clusters;
    
    public LinksBetweenClusters clusterLinks;

    protected int numNodes = 0;
    protected int switchSize = 0;
    protected int numSwitches = 0;
    protected int numClustersType1 = 0;
    protected int numClustersType2 = 0;
    protected int clusterSize;
    protected boolean mirrored;

    protected int rcvMsgs = 0;
    protected int cmpMsgs = 0;

    private int SIZE_CLUSTER_TYPE1;
    private int SIZE_CLUSTER_TYPE2 = 4;
    
    public Map<Integer, Map<Integer, Integer>> heuristic_links = new HashMap<>();
    public Map<Integer, Map<Integer, Integer>> rev_heuristic_links = new HashMap<>();
    
    public long freqHeuristicLinks[][];
    public long lastRoundUsedHeuristicLinks[][];
    
    public String cache_replacement_policy = "LRU"; //LFU LRU
    public long cache_replacement_policy_min_value;
    public long cache_replacement_policy_min_value2;
	public ArrayList<int[]> nextRoundRouting = new ArrayList<>();
	public long freqSwitchActive[][];
	
    //constant factor
	public int cf = 16;    
	public int cf_p;
    public int cf_C; 
    public int cf_n;
    /* End of Attributes */

    /**
     * Initializes the NetworkController and its switches. The constructor builds the
     * network as a balanced BST.
     * @param numNodes      Number of nodes in the network
     * @param switchSize    Number of input/output ports in the switch
     * @param netNodes      Array with the initialized NetworkNodes
     */
        public HeuristicController (
        int numNodes, int switchSize, ArrayList<NetworkNode> netNodes, boolean mirrored
    ) {
        this(numNodes, switchSize, netNodes, new ArrayList<Integer>(), mirrored);
    }

    /**
     * Initializes the NetworkController and its switches. If an edgeList is provided the tree
     * topology follow the specified one. If the edge list can't build an BST, the cons'tructor
     * builds a balanced BST instead.
     * @param numNodes      Number of nodes in the network
     * @param switchSize    Number of input/output ports in the switch
     * @param netNodes      Array with the initialized NetworkNodes
     * @param edgeList      Array with the network edges, if provided.
     */
    public HeuristicController (
        int numNodes, int switchSize, ArrayList<NetworkNode> netNodes,
        ArrayList<Integer> edgeList, boolean mirrored
    ) {
        this.numNodes = numNodes;
        this.numSwitches = 0;
        this.switchSize = switchSize;
        this.tree = new ArrayList<>();
        this.clusters = new ArrayList<>();
        this.netNodes = netNodes;
        this.mirrored = true;

        if (mirrored) {
            this.SIZE_CLUSTER_TYPE1 = 4;

        } else {
            this.SIZE_CLUSTER_TYPE1 = 3;
        }

        this.clusterSize = this.switchSize / 2;
        this.numClustersType1 = (this.numNodes + this.clusterSize - 1) / this.clusterSize;
        this.numClustersType2 = (
            this.numClustersType1 > 1 ?
            this.unionPos(this.numClustersType1 - 2, this.numClustersType1 - 1) + 1 :
            0
        );

        for (int clsId = 0; clsId < this.numClustersType1; clsId++) {
            this.clusters.add(new ArrayList<>());

            for (int i = 0; i < SIZE_CLUSTER_TYPE1; i++) {
                NetworkSwitch swt = new NetworkSwitch(
                    clsId * this.clusterSize + 1, (clsId + 1) * this.clusterSize, i,  this.netNodes
                );
                swt.setIndex(this.numSwitches++);

                this.clusters.get(clsId).add(swt);
            }
        }

        for (int clsId1 = 0; clsId1 < this.numClustersType1; clsId1++) {
            for (int clsId2 = clsId1 + 1; clsId2 < this.numClustersType1; clsId2++) {
                int clsId = this.clusters.size();
                this.clusters.add(new ArrayList<>());

                for (int swtIdx = 0; swtIdx < SIZE_CLUSTER_TYPE2; swtIdx += 2) {
                    int minIdInput = (swtIdx % 4 == 0 ? clsId2 : clsId1) * this.clusterSize + 1;
                    int minIdOutput = (swtIdx % 4 == 0 ? clsId1 : clsId2) * this.clusterSize + 1;

                    NetworkSwitch swt = new NetworkSwitch(
                        minIdInput, minIdInput + this.clusterSize - 1,
                        minIdOutput, minIdOutput + this.clusterSize - 1, swtIdx, this.netNodes
                    );
                    swt.setIndex(this.numSwitches++);

                    this.clusters.get(clsId).add(swt);

                    swt = new NetworkSwitch(
                        minIdOutput, minIdOutput + this.clusterSize - 1,
                        minIdInput, minIdInput + this.clusterSize - 1, swtIdx + 1, this.netNodes
                    );
                    swt.setIndex(this.numSwitches++);

                    this.clusters.get(clsId).add(swt);
                }
            }
        }

        clusterLinks = new LinksBetweenClusters(this.numClustersType1);
        

        this.resetRoundInfo();
        this.setupTree(edgeList);
        
        freqHeuristicLinks = new long[numNodes+1][numNodes+1];
        lastRoundUsedHeuristicLinks = new long[numNodes+1][numNodes+1];
        freqSwitchActive = new long[this.getNumClusters()][4];
        
        for(int i=1; i<=numNodes; i++)
        	for(int j=1; j<=numNodes; j++) {
        		freqHeuristicLinks[i][j] = 0;
        		lastRoundUsedHeuristicLinks[i][j] = -1;
        	}
        
        for(int i=0; i<this.getNumClusters(); i++)
        	for(int j=0; j<4; j++)
        		freqSwitchActive[i][j] = 0;     
        
        this.cf_p = (this.clusterSize < this.cf) ? this.clusterSize : this.cf;
         
        this.cf_C = (this.numClustersType1 < this.cf) ? this.numClustersType1 : this.cf;
    }

    /**
     *  Initializes the network controller under the sinalgo simulation
     */
    @Override
    public void init () {
        super.init();
    }

    /**
     * Setup the network tree based on the provided edgeList. Building over the
     * edges, if they design a conected BST, or building a balanced BST, if not.
     * @param edgeList  Array with the network edges, if provided
     */
    private void setupTree (ArrayList<Integer> edgeList) {
        this.usedNodes = new ArrayList<>();

        for (int i = 0; i <= this.numNodes; i++) {
            this.usedNodes.add(false);
            this.tree.add(new InfraNode());

        }

        if (edgeList.size() != this.numNodes) {
            this.buildBalancedTree(1, this.numNodes);
            this.setInitialCon(
                this.getInfraNode(this.numNodes + 1),
                this.getInfraNode((1 + this.numNodes) / 2)
            );

        } else {
            for (int i = 1; i <= this.numNodes; i++) {
                this.setInitialCon(
                    this.getInfraNode(edgeList.get(i - 1)),
                    this.getInfraNode(i)
                );
            }

        }

        this.updateLinks();
    }

    /**
     * Recursive method to build a balanced BST, connecting the middle node between min and max,
     * to left with the minMiddle node, between min and the middle, and to the right with the
     * maxMiddle node, between the middle and max.
     * @param min       The minimum id of the subtree
     * @param max       The maximum id of the subtree
     */
    private void buildBalancedTree (int min, int max) {
        if (min >= max)
            return;

        int middle = (min + max) / 2;
        int minMiddle = (min + middle - 1) / 2;
        int maxMiddle = (max + middle + 1) / 2;

        if (minMiddle >= min) {
            this.buildBalancedTree(min, middle - 1);
            this.setInitialCon(this.getInfraNode(middle), this.getInfraNode(minMiddle));
        }

        if (maxMiddle <= max) {
            this.buildBalancedTree(middle + 1, max);
            this.setInitialCon(this.getInfraNode(middle), this.getInfraNode(maxMiddle));

        }

    }

    /* Rotations */

    /**
     * This method selects the nodes involved in alterations over a zig-zig
     * bottom up rotation and checks if they are available to perform this
     * rotation. If they are it calls the zig-zig alteration related method
     * and return true, if they arent return false.
     * @param x         The node with the message
     * @return          True of False wether the rotation is performed
     */
    protected boolean zigBottomUp (InfraNode x) {
        /*
               y                *x
              / \      -->      / \
            *x   c             a   y
            / \                   / \
           a   b                 b   c
        */

        InfraNode y = x.getParent();
        InfraNode w = y.getParent();

        boolean leftZig = (x == y.getLeftChild());
        InfraNode b = (leftZig) ? x.getRightChild() : x.getLeftChild();

        if (this.areAvailableNodes(w, x, y, b)) {
            this.zigAlterations(w, y, x, b);

            return true;
        }

        return false;
    }

    /**
     * This method selects the nodes involved in alterations over a zig-zig
     * bottom up rotation and checks if they are available to perform this
     * rotation. If they are it calls the zig-zig alteration related method
     * and return true, if they arent return false.
     * @param x         The node with the message
     * @return          True of False wether the rotation is performed
     */
    protected boolean semiZigZigBottomUp (InfraNode x) {
        /*
                 z                 *y
                / \               /   \
               y   d             x     z
              / \      -->      / \   / \
            *x   c             a   b c   d
            / \
           a   b
        */

        InfraNode y = x.getParent();
        InfraNode z = y.getParent();
        InfraNode w = z.getParent();

        boolean leftZigZig = (y == z.getLeftChild());
        InfraNode c = (leftZigZig) ? y.getRightChild() : y.getLeftChild();

        if (this.areAvailableNodes(w, x, z, y, c)) {
            this.zigAlterations(w, z, y, c);

            return true;
        }

        return false;
    }

    protected boolean zigZigBottomUp (InfraNode x) {
        /*
                 z                 *x
                / \               /  \
               y   d             a    y
              / \      -->           / \
            *x   c                  b   z
            / \                        / \
           a   b                      c   d
        */
        InfraNode y = x.getParent();
        InfraNode z = y.getParent();
        InfraNode w = z.getParent();

        boolean leftZigZig = (y == z.getLeftChild());
        InfraNode b = (leftZigZig) ? x.getRightChild() : x.getLeftChild();
        InfraNode c = (leftZigZig) ? y.getRightChild() : y.getLeftChild();

        if (this.areAvailableNodes(w, x, y, z, b, c)) {
            this.zigZigAlterations(w, z, y, x, b, c);

            return true;
        }

        return false;
    }

    /**
     * This method selects the nodes involved in alterations over a zig-zag
     * bottom up rotation and checks if they are available to perform this
     * rotation. If they are it calls the zig-zag alteration related method
     * and return true, if they arent return false.
     * @param x         The node with the message
     * @return          True of False wether the rotation is performed
     */
    protected boolean zigZagBottomUp (InfraNode x) {
        /*
                  w              w
                 /              /
                z		      *x
               / \            /   \
              y   d          y     z
             / \	   -->  / \   / \
            a   x*         a   b c   d
               / \
              b   c
        */

        InfraNode y = x.getParent();
        InfraNode z = y.getParent();
        InfraNode w = z.getParent();

        boolean leftZigZag = (y == z.getLeftChild());
        InfraNode b = (leftZigZag) ? x.getLeftChild() : x.getRightChild();
        InfraNode c = (leftZigZag) ? x.getRightChild() : x.getLeftChild();

        if (this.areAvailableNodes(w, z, y, x, b, c)) {
            this.zigZagAlterations(w, z, y, x, b, c);

            return true;
        }

        return false;
    }

    /**
     * This method selects the nodes involved in alterations over a zig-zig
     * left top down rotation and checks if they are available to perform this
     * rotation. If they are it calls the zig-zig alteration related method
     * and return true, if they arent return false.
     * @param z         The node with the message
     * @return          True of False wether the rotation is performed
     */
    protected boolean semiZigZigLeftTopDown (InfraNode z) {
        /*
                 *z                    y
                 / \                 /   \
                y   d     -->      *x     z
               / \                 / \   / \
              x   c               a   b c   d
             / \
            a   b
        */
        InfraNode w = z.getParent();
        InfraNode y = z.getLeftChild();
        InfraNode x = y.getLeftChild();
        InfraNode c = y.getRightChild();

        if (this.areAvailableNodes(w, x, z, y, c)) {
            this.zigAlterations(w, z, y, c);

            return true;
        }

        return false;
    }

    /**
     * This method selects the nodes involved in alterations over a zig-zig
     * right top down rotation and checks if they are available to perform this
     * rotation. If they are it calls the zig-zig alteration related method
     * and return true, if they arent return false.
     * @param z         The node with the message
     * @return          True of False wether the rotation is performed
     */
    protected boolean semiZigZigRightTopDown (InfraNode z) {
        InfraNode w = z.getParent();
        InfraNode y = z.getRightChild();
        InfraNode x = y.getRightChild();
        InfraNode c = y.getLeftChild();

        if (this.areAvailableNodes(w, x, z, y, c)) {
            this.zigAlterations(w, z, y, c);

            return true;
        }

        return false;
    }

    protected boolean zigLeftTopDown (InfraNode y) {
        /*
              *y                 x
              / \      -->      / \
             x   c             a  *y
            / \                   / \
           a   b                 b   c
        */

    	InfraNode w = y.getParent();
        InfraNode x = y.getLeftChild();
        InfraNode b = x.getRightChild();

        if (this.areAvailableNodes(x, y, b)) {
            this.zigAlterations(w, y, x, b);

            return true;
        }

        return false;
    }

    protected boolean zigRightTopDown (InfraNode y) {
    	InfraNode w = y.getParent();
        InfraNode x = y.getRightChild();
        InfraNode b = x.getLeftChild();

        if (this.areAvailableNodes(x, y, b)) {
            this.zigAlterations(w, y, x, b);

            return true;
        }

        return false;
    }


    /**
     * This method selects the nodes involved in alterations over a zig-zig
     * left top down rotation and checks if they are available to perform this
     * rotation. If they are it calls the zig-zig alteration related method
     * and return true, if they arent return false.
     * @param z         The node with the message
     * @return          True of False wether the rotation is performed
     */
    protected boolean zigZigLeftTopDown (InfraNode z) {
        /*
                 z                 x
                / \               /  \
               y   d             a    y
              / \      -->           / \
             x   c                  b  *z
            / \                        / \
           a   b                      c   d
        */

        InfraNode w = z.getParent();
        InfraNode y = z.getLeftChild();
        InfraNode x = y.getLeftChild();

        InfraNode b = x.getRightChild();
        InfraNode c = y.getRightChild();

        if (this.areAvailableNodes(w, x, y, z, b, c)) {
            this.zigZigAlterations(w, z, y, x, b, c);

            return true;
        }

        return false;
    }

    /**
     * This method selects the nodes involved in alterations over a zig-zig
     * right top down rotation and checks if they are available to perform this
     * rotation. If they are it calls the zig-zig alteration related method
     * and return true, if they arent return false.
     * @param z         The node with the message
     * @return          True of False wether the rotation is performed
     */
    protected boolean zigZigRightTopDown (InfraNode z) {
        InfraNode w = z.getParent();
        InfraNode y = z.getRightChild();
        InfraNode x = y.getRightChild();

        InfraNode b = x.getLeftChild();
        InfraNode c = y.getLeftChild();

        if (this.areAvailableNodes(w, x, y, z, b, c)) {
            this.zigZigAlterations(w, z, y, x, b, c);

            return true;
        }

        return false;
    }

    /**
     * This method selects the nodes involved in alterations over a zig-zag
     * left top down rotation and checks if they are available to perform this
     * rotation. If they are it calls the zig-zag alteration related method
     * and return true, if they arent return false.
     * @param z         The node with the message
     * @return          True of False wether the rotation is performed
     */
    protected boolean zigZagLeftTopDown (InfraNode z) {
        /*
                 *z                      x
                 / \        -->       /    \
                y   d                y      z
               / \                  / \    / \
              a   x                a  *b *c  d
                 / \
                b   c
        */
        InfraNode w = z.getParent();
        InfraNode y = z.getLeftChild();
        InfraNode x = y.getRightChild();
        InfraNode b = x.getLeftChild();
        InfraNode c = x.getRightChild();

        if (this.areAvailableNodes(w, z, y, x, b, c)) {
            this.zigZagAlterations(w, z, y, x, b, c);

            return true;
        }

        return false;
    }

    /**
     * This method selects the nodes involved in alterations over a zig-zag
     * right top down rotation and checks if they are available to perform this
     * rotation. If they are it calls the zig-zag alteration related method
     * and return true, if they arent return false.
     * @param z         The node with the message
     * @return          True of False wether the rotation is performed
     */
    protected boolean zigZagRightTopDown (InfraNode z) {
        InfraNode w = z.getParent();
        InfraNode y = z.getRightChild();
        InfraNode x = y.getLeftChild();
        InfraNode b = x.getRightChild();
        InfraNode c = x.getLeftChild();

        if (this.areAvailableNodes(w, z, y, x, b, c)) {
            this.zigZagAlterations(w, z, y, x, b, c);

            return true;
        }

        return false;
    }

    /**
     * This method realizes the alterations necessary on a zig-zig rotation based on the
     * provided nodes. z becomes the new parent of c, y becomes the new parent o z and
     * z becomes the new parent of y
     * @param w         old parent of node z
     * @param z         old parent of node y
     * @param y         old parent of node x
     * @param c         old child of y
     */
    private void zigAlterations (InfraNode w, InfraNode z, InfraNode y, InfraNode c) {
        /*
                 *z                    y
                 / \                 /   \
                y   d     -->      *x     z
               / \                 / \   / \
              x   c               a   b c   d
             / \
            a   b
        */

        this.logRotation(1);

        {
            this.pushRmvEdge(w, z, true);
            this.pushRmvEdge(z, w, false);

            if (this.mirrored) {
                this.pushRmvEdge(z, y, true);
                this.pushRmvEdge(y, z, false);
            }

            this.pushRmvEdge(y, c, true);
            this.pushRmvEdge(c, y, false);

        }

        this.mapConn(z, c);
        this.mapConn(y, z, this.mirrored, false);
        this.mapConn(w, y);

        this.assertAlterations.add(new Edge(z, c, true, false));
        this.assertAlterations.add(new Edge(y, z, true, false));
        this.assertAlterations.add(new Edge(w, y, true, false));

    }

    private void zigZigAlterations (InfraNode w, InfraNode z, InfraNode y, InfraNode x, InfraNode b, InfraNode c) {
		        /*
		        z                 *x
		       / \               /  \
		      y   d             a    y
		     / \      -->           / \
		   *x   c                  b   z
		   / \                        / \
		  a   b                      c   d
		*/

        this.logRotation(2);

        {
            this.pushRmvEdge(w, z, true);
            this.pushRmvEdge(z, w, false);

            if (this.mirrored) {
                this.pushRmvEdge(z, y, true);
                this.pushRmvEdge(y, z, false);

                this.pushRmvEdge(y, x, true);
                this.pushRmvEdge(x, y, false);
            }

            this.pushRmvEdge(y, c, true);
            this.pushRmvEdge(c, y, false);

            this.pushRmvEdge(x, b, true);
            this.pushRmvEdge(b, x, false);

        }

        this.mapConn(z, c);
        this.mapConn(y, b);
        this.mapConn(y, z, this.mirrored, true);
        this.mapConn(x, y, this.mirrored, false);
        this.mapConn(w, x);

        this.assertAlterations.add(new Edge(z, c, true, false));
        this.assertAlterations.add(new Edge(y, b, true, false));
        this.assertAlterations.add(new Edge(x, y, true, false));
        this.assertAlterations.add(new Edge(y, z, true, false));
        this.assertAlterations.add(new Edge(w, x, true, false));

    }

    /**
     * This method realizes the alterations necessary on a zig-zag rotation based on the
     * provided nodes. y becomes the new parent of b, x becomes the new parent of y, z
     * becomes the new parent of c, x becomes the new parent of z and w becomes the new
     * parent o x
     * @param w         old parent of node z
     * @param z         old parent of node y
     * @param y         old parent of node x
     * @param x         node x
     * @param b         old child of x
     * @param c         old child of x
     */
    private void zigZagAlterations (
        InfraNode w, InfraNode z, InfraNode y, InfraNode x, InfraNode b, InfraNode c
    ) {
        /*
                 *z                      x
                 / \        -->       /    \
                y   d                y      z
               / \                  / \    / \
              a   x                a  *b *c  d
                 / \
                b   c
        */
        this.logRotation(2);

        {
            this.pushRmvEdge(w, z, true);
            this.pushRmvEdge(z, w, false);

            this.pushRmvEdge(z, y, true);
            this.pushRmvEdge(y, z, false);

            if (this.mirrored) {
                this.pushRmvEdge(y, x, true);
                this.pushRmvEdge(x, y, false);

            }

            this.pushRmvEdge(x, b, true);
            this.pushRmvEdge(b, x, false);

            this.pushRmvEdge(x, c, true);
            this.pushRmvEdge(c, x, false);
        }

        this.mapConn(y, b);
        this.mapConn(x, y, this.mirrored, false);
        this.mapConn(z, c);
        this.mapConn(x, z);
        this.mapConn(w, x);

        this.assertAlterations.add(new Edge(y, b, true, false));
        this.assertAlterations.add(new Edge(x, y, true, false));
        this.assertAlterations.add(new Edge(z, c, true, false));
        this.assertAlterations.add(new Edge(x, z, true, false));
        this.assertAlterations.add(new Edge(w, x, true, false));

    }

    /**
     * This function checks if a set of nodes are available to realize one step. If none of them
     * are already occupied this round it marks all of them as occupied and returns true, if not
     * return false.
     * @param nodes     Set of InfraNodes
     * @return          True if the nodes can be used for this step, false if at
     * least one of them are already occupied
     */
    protected boolean areAvailableNodes (InfraNode... nodes) {
        for (InfraNode infNode: nodes) {
            if (infNode.getId() != -1 && this.usedNodes.get(infNode.getId())) {
                return false;

            }
        }

        for (InfraNode infNode: nodes) {
            if (infNode.getId() != -1) {
                this.usedNodes.set(infNode.getId(), true);

            }
        }

        return true;
    }
    /* End of Rotations */

    /* Getters */
    /**
     * Getter for the number of network nodes in the network
     * @return          the number of nodes in the network
     */
    @Override
    public int getNumNodes () {
        return this.numNodes;
    }

    /**
     * Getter for the number of switches, the sum of number switches in clusters of type 1
     * and switches in clusters of type 2
     * @return          the number of switches
     */
    @Override
    public int getNumSwitches () {
        return this.numSwitches;
    }


    /**
     * Getter for the number of switches in the representation of clusters type 1
     * @return          the number of switches in clusters type 1
     */
    @Override
    public int getSwitchesPerClusterType1 () {
        return this.SIZE_CLUSTER_TYPE1;

    }

    /**
     * Getter for the number of switches in the representation of clusters type 2
     * @return          the number of switches in clusters type 2
     */
    public int getSwitchesPerClusterType2 () {
        return this.SIZE_CLUSTER_TYPE2;

    }

    /**
     * Getter for the numbers of clusters type 2. The result of the summation of 1 to
     * the number of i from 1 to the number of clusters type 1 - 1.
     * @return          the number of clusters type 2
     */
    @Override
    public int getNumClustersType2 () {
        return this.numClustersType2;
    }

    /**
     * Getter for the number of clusters type 1. Equals to the floor of (2 * V) / SwitchSize.
     * @return          the number of clusters type 1
     */
    @Override
    public int getNumClustersType1 () {
        return this.numClustersType1;

    }

    /**
     * Getter for the number of clusters type 1 and 2. Equals to the sum of clusters type 1
     * and clusters type 2
     * @return          the number of clusters
     */
    public int getNumClusters () {
        return this.numClustersType1 + this.numClustersType2;

    }

    /**
     * Getter for the number of vertices in a cluster. Equals to the number of ports
     * in a switch divided by 2
     * @return          the cluster size
     */
    public int getClusterSize () {
        return this.clusterSize;
    }

    /**
     * Getter for the number of ports in a clusters. Equals to the number of input ports +
     * output ports, provided by the start of the simulation
     * @return          the switch size
     */
    public int getSwitchSize () {
        return this.switchSize;
    }

    /**
     * Getter for the InfraNode with the specified id. Retrieves the InfraNode for the respective
     * NetworkNode with netNodeId
     * @param netNodeId the id of the network node
     * @return          the respective infra node
     */
    public InfraNode getInfraNode (int netNodeId) {
        return this.tree.get(netNodeId - 1);
    }

    /**
     * Getter for the NetworkNode with the specified id
     * @param netNodeId the id of the network node
     * @return          the respective network node
     */
    public NetworkNode getNetNode (int netNodeId) {
        return this.netNodes.get(netNodeId - 1);
    }

    /**
     * Getter for the NetworkNode equivalent to the InfraNode node.
     * @param node      the InfraNode
     * @return          the equivalent NetworkNode
     */
    public NetworkNode getNetNode (InfraNode node) {
        return this.netNodes.get(node.getId());

    }

    /**
     * Getter for the id of the cluster the edge fromNodeRtoNode and it's mirror
     * belongs to. </br>
     * The clusterId of two nodes in the same cluster is the floor of
     * the division between any of the nodes ids and the cluserSize. The clusterId of
     * two nodes in different clusters is calculated by adding the number of clusters
     * type 1, the maximum cluster type 1 id for fromNode or for toNode and the summation
     * of numberClustersType1 - 1 with i ranging between 1 and the minimum cluster type 1 id
     * for fromNode or for toNode.
     * @param fromNode  the parent node in the edge representation
     * @param toNode    the child node in the edge representation
     * @return          the cluster id
     */
    protected int getClusterId (InfraNode fromNode, InfraNode toNode) {
        if (this.areSameCluster(fromNode, toNode)) {
            return this.getClusterId(fromNode);

        } else {
            return this.numClustersType1 + this.unionPos(
                this.getClusterId(fromNode), this.getClusterId(toNode)
            );
        }
    }

    /**
     * Getter for the cluster id that holds every type 1 edge of the InfraNode node.
     * Given by the floor of the divistion between the node id and the clusterSize
     * @param node      InfraNode
     * @return          the cluster id
     */
    protected int getClusterId (InfraNode node) {
        return node.getId() / this.clusterSize;

    }

    /**
     * Getter for the switch id were the edge between fromNode and toNode can be represented.
     * Equals to the sum between SIZE_CLUSTER_TYPE1 * min(clusterId, numClustersType1)
     * SIZE_CLUSTER_TYPE_2 * max(0, clusterId - numClustersType1) and 1 if it is a mirrored edge,
     * toNode is the real parent of fromNode in the network, or 0 if it is a real edge,
     * fromNode is the parent of toNode.
     * @param fromNode  the parent node in the edge representation
     * @param toNode    the child node in the edge representation
     * @return          the switch id
     */
    @Override
    protected int getRoutingSwitchId (InfraNode fromNode, InfraNode toNode) {
    	int clsId = this.getClusterId(fromNode, toNode);
    	int swtOffset = fromNode.getSwtOffset(toNode);
        NetworkSwitch swt = this.clusters.get(clsId).get(swtOffset);

        if (!swt.hasLink(fromNode.getNetId(), toNode.getNetId())) {
        	fromNode.debugNode();
        	toNode.debugNode();

            System.out.println("Switch does not have valid link");
            Tools.fatalError("Switch does not have valid link");

        }

        return swt.getIndex();

    }

    /**
     * Getter for the seq flag.
     * @return  True if there is a message in the network false if there isn't
     */
    public boolean getSeq () {
        return this.seq;
    }

    /**
     * Sets the seq flag as false, called when a message reaches it's destination
     */
    public void setSeq () {
        this.seq = false;
    }

    /**
     * Returns a boolean true if the cluster type 1 id of both nodes are the same and
     * false if are different
     * @param node1 InfraNode x
     * @param node2 InfraNode y
     * @return      boolean
     */
    protected boolean areSameCluster (InfraNode node1, InfraNode node2) {
        return this.getClusterId(node1) == this.getClusterId(node2);
    }

    /**
     * Returns true if the InfraNode Id is between 0, is not a dummy node, and the number
     * of nodes in the network, is not the control root.
     *
     * @return      boolean
     */
    @Override
    protected boolean isValidNode (InfraNode node) {
        if (node.getId() == -1) {
            return false;

        } else if (node.getId() == this.numNodes) {
            return false;

        }

        return true;
    }

    /* End of Getters */

    /* Setters */
    /**
     * [OUTDATED?] -> To be replaced the logIncrementation call in the mapConn needs to be replaced.
     */
    private void setInitialCon (InfraNode fromNode, InfraNode toNode) {
        if (toNode.getId() == this.numNodes) {
            Tools.fatalError("Trying to make root node as a child");

        }

        if (fromNode.getId() > toNode.getId()) {
            fromNode.setLeftChild(toNode);

        } else {
            fromNode.setRightChild(toNode);

        }

        toNode.setParent(fromNode);
        if (!this.isValidNode(fromNode))
            return;

        Edge downEdge = new Edge(fromNode, toNode, true, true);
        Edge upEdge = new Edge(toNode, fromNode, false, true);
        this.addEdges.addLast(downEdge);
        this.addEdges.addLast(upEdge);

        return;
    }

    /**
     * Sets the connection between fromNode and toNode. Updating the former connections
     * they shared.
     * @param fromNode  the parent node
     * @param toNode    the child node
     */
    private void mapConn (InfraNode fromNode, InfraNode toNode) {
        this.mapConn(fromNode, toNode, true, true);
    }

    /**
     * Sets the connection between fromNode and toNode. Updating the former connections
     * they shared.
     * @param fromNode  the parent node
     * @param toNode    the child node
     */
    private void mapConn (InfraNode fromNode, InfraNode toNode, boolean addEdge, boolean doubleSwap) {
        if (
            (this.isValidNode(fromNode) || fromNode.getId() == this.getNumNodes()) &&
            this.isValidNode(toNode)
        ) {
            Edge downEdge = new Edge(fromNode, toNode, true, false);
            Edge upEdge = new Edge(toNode, fromNode, false, false);
            boolean left = fromNode.getId() > toNode.getId();

            if (left) {
                fromNode.setLeftChild(toNode);

            } else {
                fromNode.setRightChild(toNode);

            }
            toNode.setParent(fromNode);

            if (addEdge && fromNode.getId() != this.getNumNodes()) {
	            this.addEdges.addLast(downEdge);
	            this.addEdges.addLast(upEdge);

            } else if (fromNode.getId() != this.getNumNodes()) {
                downEdge.setSwtOffset(fromNode.getParentSwitchOffset());
                upEdge.setSwtOffset(
                    !left ? toNode.getLeftChildSwitchOffset() : toNode.getRightChildSwitchOffset()
                );

                if (doubleSwap) {
                    Edge rmvEdg = new Edge(toNode, fromNode, true, true);
                    this.rmvEdges.push(rmvEdg);
                    this.doubleSwapEdges.push(downEdge);
                    this.doubleSwapEdges.push(upEdge);

                } else {
                    this.swapEdges.push(downEdge);

                }

            	fromNode.resetParent(toNode);
            	toNode.resetChild(fromNode);

            }
        }
    }

    private void updateLinks () {
        while (!this.rmvEdges.isEmpty()) {
            Edge edge = this.rmvEdges.pop();
            int clsId = this.getClusterId(edge.getFromNode(), edge.getToNode());

            if (!edge.isInitial()) {
                NetworkSwitch swt = this.clusters.get(clsId).get(edge.getSwtOffset());
                swt.removeLink(
                    edge.getFromNode().getNetId(), edge.getToNode().getNetId()
                );
                this.logDecrementActivePorts(swt.getIndex());

            }

            if (edge.isDownward() && edge.getFromNodeId() > edge.getToNodeId()) {
                edge.getFromNode().setLeftChildSwitchOffset(-1);
                this.getNetNode(edge.getFromNode()).removeLeftChild();

            } else if (edge.isDownward()) {
                edge.getFromNode().setRightChildSwitchOffset(-1);
                this.getNetNode(edge.getFromNode()).removeRightChild();

            } else {
                edge.getFromNode().setParentSwitchOffset(-1);
                this.getNetNode(edge.getFromNode()).removeParent();

            }
        }

        while (!this.swapEdges.isEmpty()) {
            Edge edge = this.swapEdges.pop();
            InfraNode fromNode = edge.getFromNode();
            InfraNode toNode = edge.getToNode();

            if (fromNode.getId() > toNode.getId()) {
                fromNode.setLeftChildSwitchOffset(fromNode.getParentSwitchOffset());
                toNode.setParentSwitchOffset(toNode.getRightChildSwitchOffset());

                fromNode.setParentSwitchOffset(-1);
                toNode.setRightChildSwitchOffset(-1);

            } else {
                fromNode.setRightChildSwitchOffset(fromNode.getParentSwitchOffset());
                toNode.setParentSwitchOffset(toNode.getLeftChildSwitchOffset());

                fromNode.setParentSwitchOffset(-1);
                toNode.setLeftChildSwitchOffset(-1);

            }

        	this.getNetNode(toNode).swapChild(fromNode.getNetId());
        	this.getNetNode(fromNode).swapParent();

        }

        while (!this.doubleSwapEdges.isEmpty()) {
            Edge edge = this.doubleSwapEdges.pop();
            InfraNode fromNode = edge.getFromNode();
            InfraNode toNode = edge.getToNode();
            int clsId = this.getClusterId(fromNode, toNode);

            if (edge.isDownward()) {
                if (fromNode.getId() > toNode.getId()) {
                    fromNode.setLeftChildSwitchOffset(edge.getSwtOffset());

                } else {
                    fromNode.setRightChildSwitchOffset(edge.getSwtOffset());

                }

                this.clusters.get(clsId).get(edge.getSwtOffset()).updateChild(
                    fromNode.getNetId(), toNode.getNetId()
                );

            } else {
                fromNode.setParentSwitchOffset(edge.getSwtOffset());

                this.clusters.get(clsId).get(edge.getSwtOffset()).updateParent(
                    fromNode.getNetId(), toNode.getNetId()
                );
            }
        }

        /*
        //processar e esvazia fila de arestas adcionadas no turno atual, verifica se sobrescreve algum link heuristico
        Iterator<Edge> iterator = this.addEdges.iterator(); 
        while (iterator.hasNext()) { 
    		Edge edge = (Edge) iterator.next();   
        }*/ 

        while (!this.addEdges.isEmpty() && this.addEdges.peekFirst().getSwtOffset() == -1) {
        	Edge edge = this.addEdges.removeFirst();

        	this.setLink(edge.getFromNode(), edge.getToNode(), edge.isDownward(), edge.isInitial());
            
    		//int c_i = this.getClusterId(edge.getFromNode());
            //int c_j = this.getClusterId(edge.getToNode());
            //printStructures();
            //this.clusterLinks.printState();
            //System.out.println("addLink("+c_i+", "+c_j+")");
            
            //this.clusterLinks.addLink(c_i, c_j);  
        }        

        this.logEssentialLinkUpdates();
    }
    
    public void remove_HL_with_conflicts(int fromNodeId, int toNodeId, int clsId, int swtOffset, NetworkSwitch swt) {    	
    	
    	AvailablePorts avPorts = swt.getAvailablePorts(fromNodeId, toNodeId);        
    	
    	int inNodeId = swt.getConnectedInputNodeId(toNodeId);    		
		int outNodeId = swt.getConnectedOutputNodeId(fromNodeId);  
		
		if(avPorts == AvailablePorts.INPUT || avPorts == AvailablePorts.NONE) {
			
			/*System.out.println("fromNode: "+fromNodeId);
			System.out.println("toNode: "+toNodeId);
			System.out.println("inNodeId: "+inNodeId);
			System.out.println("swtOffset: "+swtOffset);
			System.out.println("swtOffHL(inNodeId, toNodeId): "+(Integer) heuristic_links_get(inNodeId, toNodeId));*/
			
			Object hl_swtOffset = heuristic_links_get(inNodeId, toNodeId);
            if(hl_swtOffset != null) {
    		
        		processRemovalHeuristicLink(inNodeId, toNodeId);
    			processRemovalHeuristicLink(toNodeId,inNodeId);
    			this.logRemoveHeuristicLink(1);
            }
    		
    	} 
		
		if(avPorts == AvailablePorts.OUTPUT || (avPorts == AvailablePorts.NONE && outNodeId != toNodeId)) {
    		
			/*System.out.println("fromNode: "+fromNodeId);
			System.out.println("toNode: "+toNodeId);
			System.out.println("outNodeId: "+outNodeId);
			System.out.println("swtOffset: "+swtOffset);
			System.out.println("swtOffHL(fromNodeId,outNodeId): "+(Integer) heuristic_links_get(fromNodeId,outNodeId));*/
    		
			Object hl_swtOffset = heuristic_links_get(fromNodeId,outNodeId);
            if(hl_swtOffset != null) {
            	
        		processRemovalHeuristicLink(fromNodeId,outNodeId);
    			processRemovalHeuristicLink(outNodeId, fromNodeId);
    			this.logRemoveHeuristicLink(1);
            }
    		
    	}        	
    	
    	/*for(OutputNode out : swt.getOutputNodes()){
    		Object swtOffset_h = heuristic_links_get(fromNodeId,out.getIndex());
        	
    		if(swtOffset_h != null && (Integer)swtOffset_h == swtOffset) {
    			processRemovalHeuristicLink(fromNodeId,out.getIndex());
    			processRemovalHeuristicLink(out.getIndex(), fromNodeId);
    			this.logRemoveHeuristicLink(1);
    			//int swt1 = (Integer) swtOffset_h;
    			//int swt2 = swt1 < 2 ? (swt1+1)%2 : (swt1-1)%2 + 2;
    			//this.logDecrementActivePorts(swt.getIndex());
    			//this.logDecrementActivePorts(this.clusters.get(clsId).get(swt2).getIndex());
    			
    		}  
    	}        	
    	
		for(InputNode in : swt.getInputNodes()){
			Object swtOffset_h = heuristic_links_get(in.getIndex(),toNodeId);
        	
    		if(swtOffset_h != null && (Integer) swtOffset_h == swtOffset) {
    			processRemovalHeuristicLink(in.getIndex(),toNodeId);
    			processRemovalHeuristicLink(toNodeId,in.getIndex());
    			this.logRemoveHeuristicLink(1);
    			//int swt1 = (Integer) swtOffset_h;
    			//int swt2 = swt1 < 2 ? (swt1+1)%2 : (swt1-1)%2 + 2;
    			//this.logDecrementActivePorts(swt.getIndex());
    			//this.logDecrementActivePorts(this.clusters.get(clsId).get(swt2).getIndex());
    		}  
    	}*/  
    }

    public void setLink (InfraNode fromNode, InfraNode toNode, boolean downward, boolean initial) {
        int clsId = this.getClusterId(fromNode, toNode);
        if (this.mirrored) {
            boolean left = (downward ?
                fromNode.getId() > toNode.getId() :
                toNode.getId() > fromNode.getId()
            );
            int swtOffset = (left ? 0 : 2) + (downward ? 0 : 1);
            Edge edge = new Edge(fromNode, toNode, downward, initial, swtOffset);
            NetworkSwitch swt = this.clusters.get(clsId).get(swtOffset);
            int swtId = swt.getIndex();
            
            remove_HL_with_conflicts(fromNode.getNetId(), toNode.getNetId(), clsId, swtOffset, swt);

            this.logIncrementActivePorts(swtId);

            if (downward) {
                swt.updateChild(fromNode.getNetId(), toNode.getNetId());
                if (left) {
                    fromNode.setLeftChildSwitchOffset(swtOffset);

                } else {
                    fromNode.setRightChildSwitchOffset(swtOffset);

                }

            } else {
                swt.updateParent(fromNode.getNetId(), toNode.getNetId());
                fromNode.setParentSwitchOffset(swtOffset);

            }

            this.addEdges.addLast(edge);

        } else {
            NetworkSwitch inSwitch = null, outSwitch = null;

            for (int swtOff = 0; swtOff < this.clusters.get(clsId).size(); swtOff++) {
                NetworkSwitch swt = this.clusters.get(clsId).get(swtOff);
                AvailablePorts avPorts = swt.getAvailablePorts(
                    fromNode.getNetId(), toNode.getNetId()
                );

                if (avPorts == AvailablePorts.BOTH) {
                    inSwitch = swt;
                    outSwitch = swt;

                    break;

                } else if (avPorts == AvailablePorts.INPUT) {
                    inSwitch = swt;

                } else if (avPorts == AvailablePorts.OUTPUT) {
                    outSwitch = swt;

                }

            }

            if (inSwitch == null || outSwitch == null) {
                Tools.fatalError(
                    "It was not possible to find a switch within" +
                    " the cluster capable of holding this edge"
                );
            }

            this.augmentingPath(fromNode, toNode, inSwitch, outSwitch, true, initial);
        }
    }

    public void logEssentialLinkUpdates () {
        Set<Pair> redundantLinks = new HashSet<Pair>();

        while (!this.addEdges.isEmpty()) {
            Edge link = this.addEdges.removeLast();
            InfraNode fromNode = link.getFromNode();
            Pair linkPair = new Pair(fromNode.getId(), link.getToNode().getId());

            if (!link.isInitial() && !redundantLinks.contains(linkPair)) {
                int clsId = this.getClusterId(fromNode, link.getToNode());
                NetworkSwitch swt = this.clusters.get(clsId).get(link.getSwtOffset());
                int swtId = swt.getIndex();
                redundantLinks.add(linkPair);
                this.logIncrementAlterations(swtId, fromNode);
            }

        }
    }

    /**
     * Returns the augmenting path between the two switches
    */
    private void augmentingPath (
        InfraNode fromNode, InfraNode toNode, NetworkSwitch cSwt, NetworkSwitch nSwt, boolean chkOutput, boolean initial
    ) {
        AvailablePorts avPorts = cSwt.getAvailablePorts(fromNode.getNetId(), toNode.getNetId());
        Edge link = new Edge(fromNode, toNode, fromNode.isDownwardEdge(toNode), initial, cSwt.getOffset());
        this.addEdges.addLast(link);

        InfraNode newFromNode = (
        	!chkOutput ? fromNode :
        	this.getInfraNode(cSwt.getConnectedInputNodeId(toNode.getNetId()))
        );
        InfraNode newToNode = (
        	chkOutput ? toNode :
    		this.getInfraNode(cSwt.getConnectedOutputNodeId(fromNode.getNetId()))
		);

        if (fromNode.isDownwardEdge(toNode)) {
        	cSwt.updateChild(fromNode.getNetId(), toNode.getNetId());
            if (fromNode.getId() > toNode.getId()) {
                fromNode.setLeftChildSwitchOffset(cSwt.getOffset());

            } else {
                fromNode.setRightChildSwitchOffset(cSwt.getOffset());

            }

        } else {
        	cSwt.updateParent(fromNode.getNetId(), toNode.getNetId());
        	fromNode.setParentSwitchOffset(cSwt.getOffset());

        }

        int swtId = cSwt.getIndex();
        this.logIncrementActivePorts(swtId);

        if (chkOutput && !avPorts.availableOutput()) {
            swtId = nSwt.getIndex();
            this.logDecrementActivePorts(swtId);
            this.augmentingPath(newFromNode, newToNode, nSwt, cSwt, !chkOutput, initial);

        } else if (!chkOutput && !avPorts.availableInput()) {
            swtId = nSwt.getIndex();
            this.logDecrementActivePorts(swtId);
            this.augmentingPath(newFromNode, newToNode, nSwt, cSwt, !chkOutput, initial);

        }

    }

    private void pushRmvEdge (InfraNode fromNode, InfraNode toNode, boolean downward) {
        if (!this.isValidNode(fromNode) || !this.isValidNode(toNode)) {
            if (downward && fromNode.getId() == this.getNumNodes()) {
                fromNode.removeLeftChild();

            } else if (!downward && toNode.getId() == this.getNumNodes()) {
                fromNode.removeParent();

            }

            return;

        }

        int swtOffset = fromNode.getSwtOffset(toNode);
        if (downward && fromNode.getId() > toNode.getId()) {
            fromNode.removeLeftChild();

        } else if (downward) {
            fromNode.removeRightChild();

        } else {
            fromNode.removeParent();

        }

        Edge edge = new Edge(fromNode, toNode, downward, false, swtOffset);
        this.rmvEdges.push(edge);

    }
    /* End of Setters

    /* Auxiliary Functions */
    /**
     * Retrieves the position for the cluster of type 2. Given by the between the
     * max(clsId1, clsId2) and the sum of terms belonging  to the arithmetic progression
     * AP(n) = ((a0 + an) * n) / 2, such that a0 is the number of clusters type 1 - 1,
     * an the number of clusters type 1 - min(clsId1, clsId2) and n the min(clsId1, clsId2)
     * @param clsId1    the cluster type 1 id for the first node
     * @param clsId2    the cluster type 1 id for the second node
     * @return          the position of the cluster type 2 in the arithmetic progression
     */
    protected int unionPos (int clsId1, int clsId2) {
        /*
            AP(n) = ((a0 + an) * n) / 2
            a0 = NUM_CLUSTERS - 1
            an = NUM_CLUSTER - 1 - clsId1 + 1
            n = clsId1
        */

        if (clsId1 > clsId2) {
            int aux = clsId1;
            clsId1 = clsId2;
            clsId2 = aux;
        }

        int apSum = (
            clsId1 != 0 ?
            ((2 * this.numClustersType1 - 1 - clsId1) * (clsId1)) / 2 :
            0
        );
        return apSum + clsId2 - clsId1 - 1;
    }

    /**
     * This method traverses the nodes that still have messages pending routing and locks them
     * and their remaining routing path. If at least one of this nodes wouldn't be able
     * to finish it's routing the simulation must be ended with an error.
     */
    protected void lockRoutingNodes () {
        while (!this.routingNodes.isEmpty()) {
            RoutingInfoMessage routMsg = this.routingNodes.poll();
            int nodeId = routMsg.getNodeId();
            InfraNode node = this.getInfraNode(nodeId);
            InfraNode dstNode = this.getInfraNode(routMsg.getDst());

            if (!this.allowRouting(node, dstNode, routMsg)) {
                Tools.fatalError("Nodes that were supposed to rout are already occupied");

            }
        }

    }
    
    public void processAdditionHeuristicLink(int fromNodeId, int toNodeId, int swtOffset) {
    	//System.out.println("added heuristic link "+fromNodeId+" "+toNodeId + " "+swtOffset);
    	//heuristic_links.put(new AbstractMap.SimpleEntry<>(fromNodeId, toNodeId), swtOffset);
		
		int clsId = this.getClusterId(this.getInfraNode(fromNodeId), this.getInfraNode(toNodeId));
		
    	NetworkSwitch swt = clusters.get(clsId).get(swtOffset);
		
		swt.addLink(fromNodeId, toNodeId);	
		
		this.logIncrementActivePorts(swt.getIndex());
		this.logIncrementAlterations(swt.getIndex(), this.getInfraNode(fromNodeId));
    	
    	// Adiciona o swtOffset ao mapa aninhado
        heuristic_links
            .computeIfAbsent(fromNodeId, k -> new HashMap<>())
            .put(toNodeId, swtOffset);
        rev_heuristic_links
        .computeIfAbsent(toNodeId, k -> new HashMap<>())
        .put(fromNodeId, swtOffset);
    
        int c_i = this.getClusterId(this.getInfraNode(fromNodeId));
        int c_j = this.getClusterId(this.getInfraNode(toNodeId));
        //printStructures();
        
        //this.clusterLinks.printState();
        //System.out.println("addLink("+c_i+", "+c_j+")");
        this.clusterLinks.addLink(c_i, c_j);
    	this.clusterLinks.addLink(c_j, c_i);
        //this.clusterLinks.printState();
    }

    public void processRemovalHeuristicLink(int fromNodeId, int toNodeId) {
    	//heuristic_links.remove(new AbstractMap.SimpleEntry<>(fromNodeId, toNodeId));
    	
    	int clsId = this.getClusterId(this.getInfraNode(fromNodeId), this.getInfraNode(toNodeId));
    	int swtOffset_h = (Integer) heuristic_links_get(fromNodeId, toNodeId);
    	NetworkSwitch swt = this.clusters.get(clsId).get(swtOffset_h);

    	swt.removeLink(fromNodeId, toNodeId);
		
		this.logDecrementActivePorts(swt.getIndex());
    	
    	// Remove a entrada do mapa aninhado
        Map<Integer, Integer> innerMap = heuristic_links.get(fromNodeId);
        if (innerMap != null) {
            innerMap.remove(toNodeId);
            // Opcional: remova o mapa interno se estiver vazio
            if (innerMap.isEmpty()) {
                heuristic_links.remove(fromNodeId);
            }
        }        
        
        innerMap = rev_heuristic_links.get(toNodeId);
        if (innerMap != null) {
            innerMap.remove(fromNodeId);
            // Opcional: remova o mapa interno se estiver vazio
            if (innerMap.isEmpty()) {
            	rev_heuristic_links.remove(toNodeId);
            }
        }    
        
        int c_i = this.getClusterId(this.getInfraNode(fromNodeId));
        int c_j = this.getClusterId(this.getInfraNode(toNodeId));
        //printStructures();
        //this.clusterLinks.printState();
        //System.out.println("removeLink("+c_i+", "+c_j+")");
        this.clusterLinks.removeLink(c_i, c_j);
        this.clusterLinks.removeLink(c_j, c_i);
        //this.clusterLinks.printState();
    }

    /**
     * This method locks the routing nodes and then, for every node with a message, if it is
     * possible, performs the rotation specified by the getRotationToPerformed, and if it is not
     * tries to rout the message 2 times. If neither step is possible, due to involved nodes being
     * locked or other issues, the node is not allowed to act in this round.
     */
    protected void updateConn () {
    	//this.printTree();
        //this.printEdges();
        //this.printHeuristicLinks();
        this.lockRoutingNodes();

        while (!this.nodesWithMsg.isEmpty()) {
            //processa mensagem de u pra v
            HasMessage hasmsg = this.nodesWithMsg.poll();
            int nodeId = hasmsg.getCurrId();

            InfraNode node = this.getInfraNode(nodeId);
            InfraNode dstNode = this.getInfraNode(hasmsg.getDst());

            freqHeuristicLinks[node.getNetId()][dstNode.getNetId()]++;
            freqHeuristicLinks[dstNode.getNetId()][node.getNetId()]++;
            lastRoundUsedHeuristicLinks[node.getNetId()][dstNode.getNetId()] = this.getCurrentRound();
            lastRoundUsedHeuristicLinks[dstNode.getNetId()][node.getNetId()] = this.getCurrentRound();
            
            //System.out.println("cf_p "+cf_p);
            //System.out.println("cf_C "+cf_C);              
            
 
            /*for(int[] routing : nextRoundRouting) {
                int i = routing[0], v = routing[1];                
                //System.out.println(i+" "+v);        
                /*Object hl_swtOffset = heuristic_links_get(v,w));
                
                int clsId = this.getClusterId(this.getInfraNode(i), this.getInfraNode(v));
                NetworkSwitch swt = this.clusters.get(clsId).get((Integer) hl_swtOffset);

                this.allowRoutingHeuristicLink(this.getInfraNode(i), this.getInfraNode(v), swt, 1);
            }
            nextRoundRouting = new ArrayList<>();*/

            //System.out.println("msg from "+node.getNetId()+" to "+dstNode.getNetId()+" priority: "+ hasmsg.priority());
            //printUsedNodes();
            
            //se tem link heuristico (u,v)
            //e pra isso, procura a chave (node, dstNode) no map heuristic_links
            Object hl_swtOffset = heuristic_links_get(node.getNetId(),dstNode.getNetId());
            if(hl_swtOffset != null) {
                //use o link e processe a mensagem
                int clsId = this.getClusterId(node, dstNode);
                NetworkSwitch swt = this.clusters.get(clsId).get((Integer) hl_swtOffset);

                this.allowRoutingHeuristicLink(node, dstNode, swt, 1);
                //System.out.println("1 RouteSD");
                //System.out.println("allowRoutingHeuristicLink "+node.getNetId()+" "+dstNode.getNetId());
            //se tem aresta de arvore (u,v)
            } else if (
                    node.getParentId() == dstNode.getId() ||
                    node.getLeftChildId() == dstNode.getId() ||
                    node.getRightChildId() == dstNode.getId()
                    ) {
                //use o link e processe a mensagem
                //System.out.println("allowRouting "+node.getNetId()+" "+dstNode.getNetId());
                //
                this.allowRouting(node, dstNode, 1);
                //System.out.println("1 RouteSD");
            } else {
                //se primeira parte do caminho de tamanho 2 for aresta de arvore
                boolean found_2hop_link = false;
                InfraNode node_i = node.getParent();
                if(
                    node_i.getParent() == dstNode ||
                    node_i.getLeftChild() == dstNode ||
                    node_i.getRightChild() == dstNode ||
                    heuristic_links_get(node_i.getNetId(),dstNode.getNetId()) != null 
                ) {
                    found_2hop_link = true;
                } 
                if(!found_2hop_link && node.getLeftChild() != null){
                    node_i = node.getLeftChild();
                    //System.out.println(node.getLeftChild().getParent());
                    if(
                        node_i.getParent() == dstNode ||
                        node_i.getLeftChild() == dstNode ||
                        node_i.getRightChild() == dstNode ||
                        heuristic_links_get(node_i.getNetId(),dstNode.getNetId()) != null 
                    ) {
                        found_2hop_link = true;
                    } 
                }
                if(!found_2hop_link && node.getRightChild() != null){
                    node_i = node.getRightChild();
                    if(
                        node_i.getParent() == dstNode ||
                        node_i.getLeftChild() == dstNode ||
                        node_i.getRightChild() == dstNode ||
                        heuristic_links_get(node_i.getNetId(),dstNode.getNetId()) != null 
                    ) {
                        found_2hop_link = true;
                    } 
                } 
                if(found_2hop_link) {
                    //System.out.println("tem link heuristico ou aresta de arvore que liga u e i e link heuristico ou aresta de arvore que liga i e v");   
                    //
                    this.allowRouting(node, node_i, 1);
                    this.areAvailableNodes1(dstNode);
                    //System.out.println("2 RouteSWD");
                } else { //se primeira parte do caminho de tamanho 2 for heuristic link
                    
                    // Busca o mapa interno associado ao 'node'
                    Map<Integer, Integer> innerMap = heuristic_links.get(node.getNetId());
                    
                    if (innerMap != null) {
                        // Itera sobre as entradas do mapa interno para verificar as condições
                        //System.out.println("numero de nos que " + node.getNetId() + " conecta:" + innerMap.entrySet().size());
                        int i = 0;
                        List<Map.Entry<Integer, Integer>> entryList = new ArrayList<>(innerMap.entrySet());
                        cf_n = Math.min(entryList.size(), cf);
                        Collections.shuffle(entryList);
                        for (Map.Entry<Integer, Integer> innerEntry : entryList) {
                            int node_iId = innerEntry.getKey();

                            node_i = getInfraNode(node_iId);
                            if ((node_i.getParent() == dstNode ||
                                node_i.getLeftChild() == dstNode ||
                                node_i.getRightChild() == dstNode ||
                                heuristic_links_get(node_iId, dstNode.getNetId()) != null)) {
                                
                                int clsId = this.getClusterId(node, node_i);                                
                                NetworkSwitch swt =  this.clusters.get(clsId).get(innerEntry.getValue());          
                                
                                found_2hop_link = true;  // Conectividade direta encontrada
                                //
                                this.allowRoutingHeuristicLink(node, node_i, swt, 1);
                                this.areAvailableNodes1(dstNode);
                                //System.out.println("2 RouteSWD");
                                break;
                            }
                            i++;
                            if(i == cf_n)
                                break;
                        }
                    }
                }                
                if(!found_2hop_link) {                            
                    //verifica se e possivel criar link heuristico entre os 2, isso se houver um availablePorts BOTH(u,v) e um availablePorts BOTH(v,u)
                    int clsId = this.getClusterId(node, dstNode);
                    
                    //int swtOffset = -1;
                    
                    boolean available = false;
                    int uv_switch=-1, vu_switch=-1;
                    //InfraNode a = null;
                    NetworkSwitch swt; AvailablePorts avPorts = null;
                    
                    if(clsId < this.numClustersType1) {                    
                        for(int swtOff = 0; swtOff < 4; swtOff++) {
                            swt = clusters.get(clsId).get(swtOff);                
                            avPorts = swt.getAvailablePorts(node.getNetId(), dstNode.getNetId());
                            if (avPorts == AvailablePorts.BOTH) {
                                uv_switch = swtOff;    
                                available = true;
                                vu_switch = (uv_switch % 2 == 0) ? uv_switch+1 : uv_switch-1;
                                break;
                                //System.out.println("u"+node.getNetId()+" v"+dstNode.getNetId() + " available at swtOff "+swtOff);
                            } 
                            
                        }
                        
                    } else {
                        //se clsid >= numClusterType1, o cluster é do tipo cross 
                        //só verificamos portas (a,b), a<b se swtOffset 1,3 
                        //e portas (b,a), a<b se swtOffset 0,2                    
                        int swtOff_uv1 = 0 +(node.getId()<dstNode.getId() ? 1 : 0);
                        int swtOff_uv2 = 3 -(node.getId()<dstNode.getId() ? 1 : 0);
                                        
                        swt = clusters.get(clsId).get(swtOff_uv1);                
                        avPorts = swt.getAvailablePorts(node.getNetId(), dstNode.getNetId());
                        if (avPorts == AvailablePorts.BOTH) {
                            uv_switch = swtOff_uv1;
                            available = true;
                            vu_switch = (swtOff_uv1 % 2 == 0) ? swtOff_uv1+1 : swtOff_uv1-1;
                            //System.out.println("u"+node.getNetId()+" v"+dstNode.getNetId() + " available at swtOff "+swtOff_uv1);
                        } else {
                            swt = clusters.get(clsId).get(swtOff_uv2);                
                            avPorts = swt.getAvailablePorts(node.getNetId(), dstNode.getNetId());
                            if (avPorts == AvailablePorts.BOTH) {
                                uv_switch = swtOff_uv2;
                                available = true;
                                vu_switch = (swtOff_uv2 % 2 == 0) ? swtOff_uv2+1 : swtOff_uv2-1;
                                //System.out.println("u"+node.getNetId()+" v"+dstNode.getNetId() + " available at swtOff "+swtOff_uv2);
                            }
                        }         
                    }
                    
                    if(available && this.areAvailableNodes1(node,dstNode)) {
                        //System.out.println("added heuristic link "+node.getNetId()+" "+dstNode.getNetId());
                        //se as duas estiverem desocupadas, adicione o link heuristico no primeiro switch e na primeira aresta ((a,b),(b,a)) disponivel 
                        //adiciona aresta no map de arestas heuristicas (map(pair(int1,int2),int swtOffset) ex: add((0,3),0), add((3,0),1)
                        //System.out.println("3 CreateSD");
                        processAdditionHeuristicLink(node.getNetId(),dstNode.getNetId(),uv_switch);
                        processAdditionHeuristicLink(dstNode.getNetId(), node.getNetId(),vu_switch);
                        
                        //System.out.println("adding "+uv_switch+" "+node.getNetId()+" "+dstNode.getNetId());
                        //System.out.println("adding "+vu_switch+" "+dstNode.getNetId()+" "+node.getNetId());
                        //swt = clusters.get(clsId).get(uv_switch);
                        //swt.addLink(node.getNetId(),dstNode.getNetId());
                        //this.logIncrementActivePorts(swt.getIndex());                    
                        //this.logIncrementAlterations(swt.getIndex(), node);
                        //swt = clusters.get(clsId).get(vu_switch);
                        //swt.addLink(dstNode.getNetId(), node.getNetId());
                        //this.logIncrementActivePorts(swt.getIndex());                    
                        //this.logIncrementAlterations(swt.getIndex(), dstNode);
                        this.logHeuristicLinks(1);
                        
                        this.areAvailableNodes(node,dstNode);
                        //this.allowRoutingHeuristicLink(node, dstNode, swt, 1);
                        //System.out.println("allowRoutingHeuristicLink "+node.getNetId()+" "+dstNode.getNetId());
                        
                    } else {
                        //se nao for possivel, vamos usar o cache replacement policy pra remover um elemento menos recentemente/frequentemente acessado 
                        //para substituir por (u,v) e outro pra substituir por (v,u)
                        boolean found = false;
                        if(this.cache_replacement_policy != "") {
                            boolean uv_available=false; 
                            int removeFromNode_uv = 0, removeToNode_uv = 0, putSwitch_uv = -1, removedLinkNode = -1;
                            this.cache_replacement_policy_min_value = this.getCurrentRound();
                            if(clsId < this.numClustersType1) {
                                for(int s=0; s<=3; s++) {
                                    swt = clusters.get(clsId).get(s);    
                                    
                                    int inNodeId = swt.getConnectedInputNodeId(dstNode.getNetId());
                                    int outNodeId = swt.getConnectedOutputNodeId(node.getNetId());
                                    avPorts = swt.getAvailablePorts(node.getNetId(), dstNode.getNetId());
                                    Object switchOffset = heuristic_links_get(inNodeId,dstNode.getNetId());
                                    //se a porta de entrada esta livre mas a de saida pertence a um link heuristico de menor freq, sobrescreva
                                    if (avPorts == AvailablePorts.INPUT && 
                                        switchOffset != null && (Integer)switchOffset == s &&
                                        applyCacheReplacementPolicy(inNodeId, dstNode.getNetId(), node.getNetId(), dstNode.getNetId()) &&
                                        this.areAvailableNodes1(this.getInfraNode(inNodeId),dstNode)) {
                                        
                                        removeFromNode_uv = inNodeId; removeToNode_uv = dstNode.getNetId(); putSwitch_uv = s; removedLinkNode = inNodeId;
                                        found = true;
                                    }
                                                    
                                    switchOffset = heuristic_links_get(node.getNetId(),outNodeId);
                                    if (avPorts == AvailablePorts.OUTPUT && 
                                        switchOffset != null && (Integer)switchOffset == s &&
                                        applyCacheReplacementPolicy(node.getNetId(), outNodeId, node.getNetId(), dstNode.getNetId()) &&
                                        this.areAvailableNodes1(node,this.getInfraNode(outNodeId))) {
                                    
                                        removeFromNode_uv = node.getNetId(); removeToNode_uv = outNodeId; putSwitch_uv = s; removedLinkNode = outNodeId;
                                        found = true;
                                        found = true;
                                    }
                                }
                                
                            } else {
                                //se clsid >= numClusterType1, o cluster é do tipo cross 
                                //só verificamos portas (a,b), a<b se swtOffset 1,3 
                                //e portas (b,a), a<b se swtOffset 0,2                
                                int swtOffset1 = 0 +(node.getId()<dstNode.getId() ? 1 : 0);
                                int swtOffset2 = 3 -(node.getId()<dstNode.getId() ? 1 : 0);                                            
                                
                            
                                swt = clusters.get(clsId).get(swtOffset1);                
                                int inNodeId = swt.getConnectedInputNodeId(dstNode.getNetId());
                                int outNodeId = swt.getConnectedOutputNodeId(node.getNetId());
                                Object switchOffset = heuristic_links_get(inNodeId,dstNode.getNetId());
                                avPorts = swt.getAvailablePorts(node.getNetId(), dstNode.getNetId());
                                if (avPorts == AvailablePorts.INPUT && 
                                    switchOffset != null && (Integer)switchOffset == swtOffset1 &&
                                    applyCacheReplacementPolicy(inNodeId, dstNode.getNetId(), node.getNetId(), dstNode.getNetId()) &&
                                    this.areAvailableNodes1(this.getInfraNode(inNodeId),dstNode)) {
                                    
                                    removeFromNode_uv = inNodeId; removeToNode_uv = dstNode.getNetId(); putSwitch_uv = swtOffset1; removedLinkNode = inNodeId;
                                    found = true;
                                } 
                                switchOffset = heuristic_links_get(node.getNetId(),outNodeId);
                                if (avPorts == AvailablePorts.OUTPUT && 
                                    switchOffset != null && (Integer)switchOffset == swtOffset1 &&
                                    applyCacheReplacementPolicy(node.getNetId(), outNodeId, node.getNetId(), dstNode.getNetId()) &&
                                    this.areAvailableNodes1(node,this.getInfraNode(outNodeId))) {
                                    
                                    removeFromNode_uv = node.getNetId(); removeToNode_uv = outNodeId; putSwitch_uv = swtOffset1; removedLinkNode = outNodeId;
                                    found = true;
                                }
                                
                                swt = clusters.get(clsId).get(swtOffset2);                
                                inNodeId = swt.getConnectedInputNodeId(dstNode.getNetId());
                                outNodeId = swt.getConnectedOutputNodeId(node.getNetId());
                                switchOffset = heuristic_links_get(inNodeId,dstNode.getNetId());
                                avPorts = swt.getAvailablePorts(node.getNetId(), dstNode.getNetId());
                                if (avPorts == AvailablePorts.INPUT && 
                                    switchOffset != null && (Integer)switchOffset == swtOffset2 &&
                                    applyCacheReplacementPolicy(inNodeId, dstNode.getNetId(), node.getNetId(), dstNode.getNetId()) &&
                                    this.areAvailableNodes1(this.getInfraNode(inNodeId),dstNode)) {
                                        
                                    removeFromNode_uv = inNodeId; removeToNode_uv = dstNode.getNetId(); putSwitch_uv = swtOffset2; removedLinkNode = inNodeId;
                                    found = true;
                                } 
                                switchOffset = heuristic_links_get(node.getNetId(),outNodeId);
                                if (avPorts == AvailablePorts.OUTPUT && 
                                    switchOffset != null && (Integer)switchOffset == swtOffset2 &&
                                    applyCacheReplacementPolicy(node.getNetId(), outNodeId, node.getNetId(), dstNode.getNetId()) &&
                                    this.areAvailableNodes1(node,this.getInfraNode(outNodeId))) {
                                    
                                    removeFromNode_uv = node.getNetId(); removeToNode_uv = outNodeId; putSwitch_uv = swtOffset2; removedLinkNode = outNodeId;
                                    found = true;
                               }   
                                       
                            }
                            if(found && this.areAvailableNodes1(node,this.getInfraNode(removedLinkNode), dstNode)) {
                                //System.out.println("4 LinkReplacement1Hop");
                                int putSwitch_vu = (putSwitch_uv % 2 == 0) ? putSwitch_uv+1 : putSwitch_uv-1;
                                if(!uv_available) {
                                    //System.out.println("removing "+removeFromNode_uv+" "+removeToNode_uv);
                                    processRemovalHeuristicLink(removeFromNode_uv,removeToNode_uv);
                                    processRemovalHeuristicLink(removeToNode_uv,removeFromNode_uv);
                                    this.logRemoveHeuristicLink(1);
                                    //this.logDecrementActivePorts(this.clusters.get(clsId).get(putSwitch_uv).getIndex());
                                    //this.logDecrementActivePorts(this.clusters.get(clsId).get(putSwitch_vu).getIndex());
                                }
                                
                                //System.out.println("adding "+putSwitch_uv+" "+node.getNetId()+" "+dstNode.getNetId());
                                //System.out.println("adding "+putSwitch_vu+" "+dstNode.getNetId()+" "+node.getNetId());
                                processAdditionHeuristicLink(node.getNetId(),dstNode.getNetId(),putSwitch_uv);
                                //swt = clusters.get(clsId).get(putSwitch_uv);    
                                //swt.addLink(node.getNetId(),dstNode.getNetId());
                                //this.logIncrementActivePorts(swt.getIndex());                    
                                //this.logIncrementAlterations(putSwitch_uv, node);
                                processAdditionHeuristicLink(dstNode.getNetId(),node.getNetId(),putSwitch_vu);
                                //swt = clusters.get(clsId).get(putSwitch_vu);    
                                //swt.addLink(dstNode.getNetId(),node.getNetId());
                                //this.logIncrementActivePorts(swt.getIndex());                    
                                //this.logIncrementAlterations(putSwitch_vu, dstNode);
                                this.logHeuristicLinks(1);
                                this.areAvailableNodes(node,this.getInfraNode(removedLinkNode),dstNode);
                            }                   
                        } 

                        if(!found){
                            
                            //verifica se e possivel aproveitar um link heuristico existente como metade de um caminho de tam 2
                            Map<Integer, Integer> innerMap = heuristic_links.get(node.getNetId());
                            int wv_switch = -1, vw_switch = -1;
                            int node_w_id = -1, clsid_wv = -1;
                            InfraNode node_w = null;
                            if (innerMap != null) {
                                // Itera sobre as entradas do mapa interno para verificar as condições
                                //System.out.println("numero de nos que " + node.getNetId() + " conecta:" + innerMap.entrySet().size());
                                int i = 0;
                                List<Map.Entry<Integer, Integer>> entryList = new ArrayList<>(innerMap.entrySet());
                                cf_n = Math.min(entryList.size(), cf);
                                Collections.shuffle(entryList);
                                for (Map.Entry<Integer, Integer> innerEntry : entryList) {
                                    node_w_id = innerEntry.getKey();

                                    node_w = getInfraNode(node_w_id);
                                    //int cluster_w = this.getClusterId(node_w);
                                    
                                    clsid_wv = this.getClusterId(node_w, dstNode);
                                    
                                    List<Integer> swtOffs;
                                    if(clsid_wv < this.numClustersType1) {  
                                        swtOffs = Arrays.asList(0,1,2,3);
                                    } else {
                                        int swtOff_ui1 = 0 +(node.getId()<node_w_id ? 1 : 0);
                                        int swtOff_ui2 = 3 -(node.getId()<node_w_id ? 1 : 0);
                                        swtOffs = Arrays.asList(swtOff_ui1, swtOff_ui2);
                                    }
                                    //int limitador = cf_n;
                                    for (int swtOff : swtOffs) {                                        
                                        swt = clusters.get(clsid_wv).get(swtOff);                
                                        avPorts = swt.getAvailablePorts(node_w.getNetId(), dstNode.getNetId());
                                        if (avPorts == AvailablePorts.BOTH) {
                                            wv_switch = swtOff;
                                            vw_switch =  (swtOff % 2 == 0) ? swtOff+1 : swtOff-1;
                                            found = true;
                                            break;
                                            
                                        }
                                    }
                                    if(found)
                                        break;  
                            
                                    i++;
                                    if(i == cf_n)
                                        break;
                                }
                                if(!found) {
                                    InfraNode[] test_nodes = {node.getParent(),node.getLeftChild(),node.getRightChild()};
                                    for(InfraNode test_node: test_nodes) {
                                        if(test_node.getId() > -1 && test_node.getId() < this.numNodes){
                                            node_w = test_node;
                                            node_w_id = node_w.getNetId();
                                            clsid_wv = this.getClusterId(node_w, dstNode);
                                            
                                            List<Integer> swtOffs;
                                            if(clsid_wv < this.numClustersType1) {  
                                                swtOffs = Arrays.asList(0,1,2,3);
                                            } else {
                                                int swtOff_ui1 = 0 +(node_w.getId()<dstNode.getId() ? 1 : 0);
                                                int swtOff_ui2 = 3 -(node_w.getId()<dstNode.getId() ? 1 : 0);
                                                swtOffs = Arrays.asList(swtOff_ui1, swtOff_ui2);
                                            }
                                            //int limitador = cf_n;
                                            for (int swtOff : swtOffs) {                                        
                                                swt = clusters.get(clsid_wv).get(swtOff);                
                                                avPorts = swt.getAvailablePorts(node_w.getNetId(), dstNode.getNetId());
                                                if (avPorts == AvailablePorts.BOTH) {
                                                    wv_switch = swtOff;
                                                    vw_switch = (swtOff % 2 == 0) ? swtOff+1 : swtOff-1;
                                                    found = true;
                                                    break;
                                                    
                                                }
                                            }
                                            if(found) break;
                                        }                                        
                                    }
                                }
                                if(found && this.areAvailableNodes1(node_w,dstNode)) {
                                    //System.out.println("5 CreateSWOrCreateWD");
                                    processAdditionHeuristicLink(node_w_id,dstNode.getNetId(),wv_switch);
                                    //swt = clusters.get(clsid_wv).get(wv_switch);    
                                    //swt.addLink(node_w_id,dstNode.getNetId());
                                    //this.logIncrementActivePorts(swt.getIndex());                    
                                    //this.logIncrementAlterations(swt.getIndex(), node);
                                    
                                    processAdditionHeuristicLink(dstNode.getNetId(),node_w_id,vw_switch);
                                    //swt = clusters.get(clsid_wv).get(vw_switch);    
                                    //swt.addLink(dstNode.getNetId(),node_w_id);
                                    //this.logIncrementActivePorts(swt.getIndex());                    
                                    //this.logIncrementAlterations(swt.getIndex(), this.getInfraNode(middleNode));

                                    this.logHeuristicLinks(1);
                                    this.areAvailableNodes(node_w,dstNode);
                                }
                            }
                            if(!found){
                                
                                //verifica se e possivel aproveitar um link heuristico existente como metade de um caminho de tam 2
                                innerMap = rev_heuristic_links.get(dstNode.getNetId());
                                int uw_switch = -1, wu_switch = -1;
                                node_w_id = -1;
                                int clsid_uw = -1;
                                node_w = null;
                                if (innerMap != null) {
                                    // Itera sobre as entradas do mapa interno para verificar as condições
                                    //System.out.println("numero de nos que " + node.getNetId() + " conecta:" + innerMap.entrySet().size());
                                    int i = 0;
                                    List<Map.Entry<Integer, Integer>> entryList = new ArrayList<>(innerMap.entrySet());
                                    cf_n = Math.min(entryList.size(),cf);
                                    Collections.shuffle(entryList);
                                    for (Map.Entry<Integer, Integer> innerEntry : entryList) {
                                        node_w_id = innerEntry.getKey();

                                        node_w = getInfraNode(node_w_id);
                                        //int cluster_w = this.getClusterId(node_w);
                                        
                                        clsid_uw = this.getClusterId(node, node_w);
                                        
                                        List<Integer> swtOffs;
                                        if(clsid_uw < this.numClustersType1) {  
                                            swtOffs = Arrays.asList(0,1,2,3);
                                        } else {
                                            int swtOff_ui1 = 0 +(node.getId()<node_w_id ? 1 : 0);
                                            int swtOff_ui2 = 3 -(node.getId()<node_w_id ? 1 : 0);
                                            swtOffs = Arrays.asList(swtOff_ui1, swtOff_ui2);
                                        }
                                        //int limitador = cf_n;
                                        for (int swtOff : swtOffs) {                                        
                                            swt = clusters.get(clsid_uw).get(swtOff);                
                                            avPorts = swt.getAvailablePorts(node.getNetId(), node_w.getNetId());
                                            if (avPorts == AvailablePorts.BOTH) {
                                                uw_switch = swtOff;
                                                wu_switch = (swtOff % 2 == 0) ? swtOff+1 : swtOff-1;
                                                found = true;
                                                break;
                                                
                                            }
                                        }
                                        if(found)
                                            break;  
                                
                                        i++;
                                        if(i == cf_n)
                                            break;
                                    }
                                    if(!found) {
                                        InfraNode[] test_nodes = {dstNode.getParent(),dstNode.getLeftChild(),dstNode.getRightChild()};
                                        for(InfraNode test_node: test_nodes) {                                            
                                            if(test_node.getId() > -1 && test_node.getId() < this.numNodes){
                                                node_w = test_node;
                                                node_w_id = node_w.getNetId();
                                                clsid_uw = this.getClusterId(node, node_w);
                                                
                                                List<Integer> swtOffs;
                                                if(clsid_uw < this.numClustersType1) {  
                                                    swtOffs = Arrays.asList(0,1,2,3);
                                                } else {
                                                    int swtOff_ui1 = 0 +(node.getId()<node_w.getId() ? 1 : 0);
                                                    int swtOff_ui2 = 3 -(node.getId()<node_w.getId() ? 1 : 0);
                                                    swtOffs = Arrays.asList(swtOff_ui1, swtOff_ui2);
                                                }
                                                //int limitador = cf_n;
                                                for (int swtOff : swtOffs) {                                        
                                                    swt = clusters.get(clsid_uw).get(swtOff);                
                                                    avPorts = swt.getAvailablePorts(node.getNetId(), node_w.getNetId());
                                                    if (avPorts == AvailablePorts.BOTH) {
                                                        uw_switch = swtOff;
                                                        wu_switch = (swtOff % 2 == 0) ? swtOff+1 : swtOff-1;
                                                        found = true;
                                                        break;
                                                        
                                                    }
                                                }
                                                if(found) break;
                                            }                                        
                                        }
                                    }
                                    if(found && this.areAvailableNodes1(node,node_w)) {
                                        //System.out.println("5 CreateSWOrCreateWD");
                                        processAdditionHeuristicLink(node.getNetId(),node_w_id,uw_switch);
                                        //swt = clusters.get(clsid_uw).get(uw_switch);    
                                        //swt.addLink(node.getNetId(),node_w_id);
                                        //this.logIncrementActivePorts(swt.getIndex());                    
                                        //this.logIncrementAlterations(swt.getIndex(), node);
                                        
                                        processAdditionHeuristicLink(node_w_id,node.getNetId(),wu_switch);
                                        //swt = clusters.get(clsid_uw).get(wu_switch);    
                                        //swt.addLink(node_w_id,node.getNetId());
                                        //this.logIncrementActivePorts(swt.getIndex());                    
                                        //this.logIncrementAlterations(swt.getIndex(), node);
                                        
                                        this.logHeuristicLinks(1);
                                        this.areAvailableNodes(node,node_w);
                                    }
                                }
                            }
                            if(!found) {
                                //se nao houver, buscamos criar link de tamanho 2
                                int cls_ui=-1, cls_iv=-1, ui_switch=-1, iu_switch=-1, iv_switch=-1, vi_switch=-1;
                                int middleNode=-1;
                                boolean ui_available = false, iv_available = false;
                                
                                /*
                                List<Map.Entry<Integer, Integer>> clusters_i_menos_links_com_u = this.clusterLinks.getTopNEntries(this.getClusterId(node),cf_C);                                
                               	List<Map.Entry<Integer, Integer>> clusters_i_menos_links_com_v = this.clusterLinks.getTopNEntries(this.getClusterId(dstNode),cf_C);
                                
                                Set<Integer> unionKeys = new HashSet<>();

                                for (Map.Entry<Integer, Integer> e : clusters_i_menos_links_com_u) {
                                    unionKeys.add(e.getKey());
                                }

                                for (Map.Entry<Integer, Integer> e : clusters_i_menos_links_com_v) {
                                    unionKeys.add(e.getKey());
                                }

                                for (Integer clusterId : unionKeys) {
                                    // lógica aqui
                                    System.out.println(clusterId);
                                }*/
                                
                                //clusters_i_menos_links_com_u
                                List<Map.Entry<Integer, Integer>> topN = this.clusterLinks.getTopNEntries(this.getClusterId(node),cf_C);
                                for(Map.Entry<Integer, Integer> cluster_i_menos_links_com_u : topN) {
                                    int cluster_i = cluster_i_menos_links_com_u.getKey();
                                    
                                    int w_min = cluster_i * this.clusterSize + 1;
                                    int w_max = (cluster_i + 1) * this.clusterSize;
                                    
                                    cls_ui = this.getClusterId(node, this.getInfraNode(w_min));
                                    cls_iv = this.getClusterId(this.getInfraNode(w_min),dstNode);

                                    ui_switch=-1; iu_switch=-1; iv_switch=-1; vi_switch=-1;                                                                                   
                                
                                    List<Integer> w_list = new ArrayList<>(w_max - w_min + 1);
                                    for (int w = w_min; w <= w_max; w++) {
                                    	w_list.add(w);
                                    }
                                    Collections.shuffle(w_list);
                                    for(int i = 0; i < cf_p; i++) {
                                    	int w = w_list.get(i);                                    	
                                    	
                                    	if( w > this.numNodes ||
                                    		w == node.getNetId() || 
                                    		w == dstNode.getNetId()) continue; 
                                    	
                                        ui_available=false;                                         
                                    	
                                    	List<Integer> swtOffs;
                                        if(cls_ui < this.numClustersType1) {  
                                            swtOffs = Arrays.asList(0,1,2,3);
                                        } else {
                                            int swtOff_ui1 = 0 +(node.getNetId()<w ? 1 : 0);
                                            int swtOff_ui2 = 3 -(node.getNetId()<w ? 1 : 0);
                                            swtOffs = Arrays.asList(swtOff_ui1, swtOff_ui2);
                                        }  

                                        for (int swtOff : swtOffs) {
                                            swt = clusters.get(cls_ui).get(swtOff); 	         
                                                
                                            //System.out.println(i.getIndex());                                                    
                           
                                            avPorts = swt.getAvailablePorts(node.getNetId(), w);
                                            if(avPorts == AvailablePorts.BOTH){
                                                ui_available = true; ui_switch = swtOff;
                                                iu_switch = swtOff < 2 ? (swtOff+1)%2 : (swtOff-1)%2 + 2;                                                        
                                                middleNode = w;
                                                break;
                                            }
                                        }
                                        
                                        if(!ui_available) continue;    
                                        
                                        iv_available=false;  
                                        
                                        List<Integer> swtOffsIV;
                                        if(cls_iv < this.numClustersType1) {  
                                            swtOffsIV = Arrays.asList(0,1,2,3);
                                        } else {
                                            int swtOff_iv1 = 0 +(w<dstNode.getNetId() ? 1 : 0);
                                            int swtOff_iv2 = 3 -(w<dstNode.getNetId() ? 1 : 0);
                                            swtOffsIV = Arrays.asList(swtOff_iv1, swtOff_iv2);
                                        }
                                              
                                        for (int swtOff1 : swtOffsIV) {
                                            NetworkSwitch swt1 = clusters.get(cls_iv).get(swtOff1);                                                 
                                        
                                            avPorts = swt1.getAvailablePorts(w, dstNode.getNetId());
                                            if(avPorts == AvailablePorts.BOTH && (cls_iv != cls_ui || swtOff1!=iu_switch)){
                                                iv_available = true; iv_switch = swtOff1; 
                                                vi_switch = (swtOff1 % 2 == 0) ? swtOff1+1 : swtOff1-1;
                                                break;
                                            }
                                        }
                                        if(ui_available && iv_available) break;
                                    }  
                                    if(ui_available && iv_available) break;
                                
                                    /*if(!found){
                                        Map.Entry<Integer, Integer> cluter_iv_menos_links = this.clusterLinks.getMinLinksEntry(this.getClusterId(dstNode));
                                        cluster_i = cluter_iv_menos_links.getKey();
                                        cls_ui = this.getClusterId(node, this.getInfraNode(cluster_i*this.clusterSize + 1));
                                        cls_iv = this.getClusterId(this.getInfraNode(cluster_i*this.clusterSize + 1),dstNode);
                                        //ArrayList<NetworkSwitch> switches = clusters.get(clsId);
                                        ui_switch=-1; iu_switch=-1; iv_switch=-1; vi_switch=-1;
                                        //InfraNode a = null;                                
                                        
                                        if(cls_ui < this.numClustersType1) {  
                                            swtOffs = Arrays.asList(0,1,2,3);
                                        } else {
                                            int swtOff_ui1 = 0 +(node.getId()<this.getInfraNode(cluster_i*this.clusterSize + 1).getId() ? 1 : 0);
                                            int swtOff_ui2 = 3 -(node.getId()<this.getInfraNode(cluster_i*this.clusterSize + 1).getId() ? 1 : 0);
                                            swtOffs = Arrays.asList(swtOff_ui1, swtOff_ui2);
                                        }
                                        for (int swtOff : swtOffs) {
                                            swt = clusters.get(cls_ui).get(swtOff);   
                                            if(!swt.getInputId2NodeFromId(node.getNetId()).isActive()) {
                                                for(OutputNode i : swt.getOutputNodes()){
                                                    if(!i.isActive()) {
                                                        for(int swtOff2 = 0; swtOff2 < 4; swtOff2++) {
                                                            NetworkSwitch swt2 = clusters.get(cls_iv).get(swtOff2);  
                                                            if(swt2.getAvailablePorts(i.getIndex(), dstNode.getNetId()) == AvailablePorts.BOTH) {
                                                                ui_switch = swtOff;
                                                                iu_switch = swtOff < 2 ? (swtOff+1)%2 : (swtOff-1)%2 + 2;
                                                                iv_switch = swtOff2;
                                                                vi_switch = swtOff2 < 2 ? (swtOff2+1)%2 : (swtOff2-1)%2 + 2;
                                                                
                                                                if(cls_ui != cls_iv || (iu_switch != iv_switch)) {
                                                                    middleNode = i.getIndex();
                                                                    found = true;
                                                                    break;                                                    
                                                                }
                                                            }                                                    
                                                        }
                                                        if(found)
                                                            break; 
                                                    }
                                                }
                                                if(found)
                                                    break; 
                                            }
                                        } 
                                    }*/                   
                                }
                                        
                                if(ui_available && iv_available && this.areAvailableNodes1(node,this.getInfraNode(middleNode),dstNode)) {
                                    //System.out.println("6 CreateSWCreateWD");
                                    processAdditionHeuristicLink(node.getNetId(),middleNode,ui_switch);
                                    //swt = clusters.get(cls_ui).get(ui_switch);    
                                    //swt.addLink(node.getNetId(),middleNode);
                                    //this.logIncrementActivePorts(swt.getIndex());                    
                                    //this.logIncrementAlterations(swt.getIndex(), node);
                                    
                                    processAdditionHeuristicLink(middleNode,node.getNetId(),iu_switch);
                                    //swt = clusters.get(cls_ui).get(iu_switch);    
                                    //swt.addLink(middleNode,node.getNetId());
                                    //this.logIncrementActivePorts(swt.getIndex());                    
                                    //this.logIncrementAlterations(swt.getIndex(), this.getInfraNode(middleNode));

                                    processAdditionHeuristicLink(middleNode,dstNode.getNetId(),iv_switch);
                                    //swt = clusters.get(cls_iv).get(iv_switch);    
                                    //swt.addLink(middleNode,dstNode.getNetId());
                                    //this.logIncrementActivePorts(swt.getIndex());                    
                                    //this.logIncrementAlterations(swt.getIndex(), this.getInfraNode(middleNode));
                                    
                                    processAdditionHeuristicLink(dstNode.getNetId(),middleNode,vi_switch);
                                    //swt = clusters.get(cls_iv).get(vi_switch);    
                                    //swt.addLink(dstNode.getNetId(),middleNode);
                                    //this.logIncrementActivePorts(swt.getIndex());                    
                                    //this.logIncrementAlterations(swt.getIndex(), dstNode);
                                    
                                    this.logHeuristicLinks(2);
                                    this.areAvailableNodes(node,this.getInfraNode(middleNode),dstNode);
                                } else {
                                    //agora, verifica de acordo com o cache replacement policy, se e possivel sobrescrever links heuristicos 
                                    //menos recentemente/frequentemente acessados por um novo link heuristico
                                    
                                    //se nao for possivel, vamos usar o cache replacement policy pra remover um elemento menos recentemente/frequentemente acessado 
                                    //para substituir por (u,v) e outro pra substituir por (v,u)
                                    
                                    boolean found_ui = false; boolean found_iv = false; 
                                    ui_available=false; iv_available=false;
                                    int removeFromNode_ui = -1, removeToNode_ui = -1, removedLinkNode1=-1, removedLinkNode2= -1, putSwitch_ui = -1, putSwitch_iu = -1, putSwitch_vi = -1, removeFromNode_iv = -1, removeToNode_iv = -1, putSwitch_iv = -1;
                                    boolean final_ui_available = false; 
                                    boolean final_iv_available = false;
                                    int final_middleNode = middleNode; 
                                    int final_cls_ui = -1; 
                                    int final_cls_iv = -1; 
                                    int final_removedLinkNode1 = -1; 
                                    int final_removedLinkNode2 = -1;
                                    int final_removeFromNode_ui = -1; 
                                    int final_removeToNode_ui = -1;
                                    int final_putSwitch_ui = -1; 
                                    int final_putSwitch_iu = -1;
                                    int final_removeFromNode_iv = -1; 
                                    int final_removeToNode_iv = -1;
                                    int final_putSwitch_iv = -1; 
                                    int final_putSwitch_vi = -1;
                                    found = false;
                                    
                                    middleNode = -1;
                                    if(this.cache_replacement_policy != "") {   
                                    	long global_link_replacement_score = 2 * this.getCurrentRound();
                                        topN = this.clusterLinks.getTopNEntries(this.getClusterId(node),cf_C);
                                        for(Map.Entry<Integer, Integer> cluster_ui_menos_links : topN) {
                                            //cluster_ui_menos_links = this.clusterLinks.getMinLinksEntry(this.getClusterId(node));
                                            int cluster_i = cluster_ui_menos_links.getKey();
                                            
                                            int w_min = cluster_i * this.clusterSize + 1;
                                            int w_max = (cluster_i + 1) * this.clusterSize;
                                            
                                            cls_ui = this.getClusterId(node, this.getInfraNode(w_min));
                                            cls_iv = this.getClusterId(this.getInfraNode(w_min),dstNode);
                                            //ArrayList<NetworkSwitch> switches = clusters.get(clsId);
                                            ui_switch=-1; iu_switch=-1; iv_switch=-1; vi_switch=-1;
                                            //InfraNode a = null;                                                                                      
                                        
                                            List<Integer> w_list = new ArrayList<>(w_max - w_min + 1);
                                            for (int w = w_min; w <= w_max; w++) {
                                            	w_list.add(w);
                                            }
                                            Collections.shuffle(w_list);
                                            for(int i = 0; i < cf_p; i++) {
                                            	int w = w_list.get(i);
                                            	
                                            	if( w > this.numNodes ||
                                            		w == node.getNetId() || 
                                            		w == dstNode.getNetId()) continue; 
                                            	
                                                ui_available=false; 
                                                found_ui = false;
                                                
                                            	removeFromNode_ui = -1; removeToNode_ui = -1; putSwitch_ui = -1;
                                                
                                            	List<Integer> swtOffs;
                                                if(cls_ui < this.numClustersType1) {  
                                                    swtOffs = Arrays.asList(0,1,2,3);
                                                } else {
                                                    int swtOff_ui1 = 0 +(node.getNetId()<w ? 1 : 0);
                                                    int swtOff_ui2 = 3 -(node.getNetId()<w ? 1 : 0);
                                                    swtOffs = Arrays.asList(swtOff_ui1, swtOff_ui2);
                                                }  
                                                this.cache_replacement_policy_min_value = this.getCurrentRound();  
                                            	for (int swtOff : swtOffs) {
                                                    swt = clusters.get(cls_ui).get(swtOff); 	                                             
                                   
                                                    avPorts = swt.getAvailablePorts(node.getNetId(), w);
                                                    if(avPorts == AvailablePorts.BOTH){
                                                        ui_available = true; putSwitch_ui = swtOff; found_ui = true;
                                                        putSwitch_iu = swtOff < 2 ? (swtOff+1)%2 : (swtOff-1)%2 + 2;                                                        
                                                        middleNode = w; removedLinkNode1 = node.getNetId();
                                                        this.cache_replacement_policy_min_value = 0;
                                                        break;
                                                    } else {
                                                        int inNodeId = swt.getConnectedInputNodeId(w);
                                                        int outNodeId = swt.getConnectedOutputNodeId(node.getNetId());
                                                        //avPorts = swt.getAvailablePorts(node.getNetId(), i.getIndex());
                                                        Object switchOffset = heuristic_links_get(inNodeId,w);
                                                        //se a porta de entrada esta livre mas a de saida pertence a um link heuristico de menor freq, sobrescreva
                                                        if (avPorts == AvailablePorts.INPUT && 
                                                            switchOffset != null && (Integer)switchOffset == swtOff &&
                                                            applyCacheReplacementPolicy(inNodeId, w, node.getNetId(), w) &&
                                                            this.areAvailableNodes1(this.getInfraNode(inNodeId),this.getInfraNode(w))) {
                                                            
                                                            removeFromNode_ui = inNodeId; removeToNode_ui= w; putSwitch_ui = swtOff;
                                                            putSwitch_iu = (swtOff % 2 == 0) ? swtOff+1 : swtOff-1;                                                        
                                                            middleNode = w; removedLinkNode1 = inNodeId;
                                                            found_ui = true;
                                                        } 
                                                        
                                                        switchOffset = heuristic_links_get(node.getNetId(),outNodeId);
                                                        if (avPorts == AvailablePorts.OUTPUT && 
                                                            switchOffset != null && (Integer)switchOffset == swtOff &&
                                                            applyCacheReplacementPolicy(node.getNetId(), outNodeId, node.getNetId(), w) &&
                                                            this.areAvailableNodes1(node,this.getInfraNode(outNodeId))) {
                                                        
                                                            removeFromNode_ui = node.getNetId(); removeToNode_ui = outNodeId; putSwitch_ui = swtOff;
                                                            putSwitch_iu = (swtOff % 2 == 0) ? swtOff+1 : swtOff-1;                                                      
                                                            middleNode = w; removedLinkNode1 = outNodeId;
                                                            found_ui = true;
                                                        }
                                                    }
                                                }
                                                
                                                if(!found_ui) continue;    
                                                
                                                found_iv = false;
                                                
                                                iv_available=false;  
                                                
                                                removeFromNode_iv = -1; removeToNode_iv = -1; putSwitch_iv = -1;
                                                List<Integer> swtOffsIV;
                                                if(cls_iv < this.numClustersType1) {  
                                                    swtOffsIV = Arrays.asList(0,1,2,3);
                                                } else {
                                                    int swtOff_iv1 = 0 +(w<dstNode.getNetId() ? 1 : 0);
                                                    int swtOff_iv2 = 3 -(w<dstNode.getNetId() ? 1 : 0);
                                                    swtOffsIV = Arrays.asList(swtOff_iv1, swtOff_iv2);
                                                }
                                                this.cache_replacement_policy_min_value2 = this.getCurrentRound();                                                
                                                for (int swtOff1 : swtOffsIV) {
                                                    NetworkSwitch swt1 = clusters.get(cls_iv).get(swtOff1);                                                 
                                                
                                                    avPorts = swt1.getAvailablePorts(w, dstNode.getNetId());
                                                    if(avPorts == AvailablePorts.BOTH && (cls_iv != cls_ui || swtOff1!=putSwitch_iu)){
                                                        iv_available = true; putSwitch_iv = swtOff1; found_iv = true; 
                                                        putSwitch_vi = (swtOff1 % 2 == 0) ? swtOff1+1 : swtOff1-1; removedLinkNode2 = dstNode.getNetId();
                                                        this.cache_replacement_policy_min_value2 = 0;  
                                                        break;
                                                    } else {
                                                        int inNodeId = swt1.getConnectedInputNodeId(dstNode.getNetId());
                                                        int outNodeId = swt1.getConnectedOutputNodeId(w);
                                                        //avPorts = swt1.getAvailablePorts(i.getIndex(), dstNode.getNetId());
                                                        Object switchOffset = heuristic_links_get(inNodeId,dstNode.getNetId());
                                                        //se a porta de entrada esta livre mas a de saida pertence a um link heuristico de menor freq, sobrescreva
                                                        if (avPorts == AvailablePorts.INPUT  && (cls_iv != cls_ui  || swtOff1!=putSwitch_iu) &&
                                                            switchOffset != null && (Integer)switchOffset == swtOff1 &&
                                                            this.areAvailableNodes1(this.getInfraNode(inNodeId),dstNode) &&
                                                            applyCacheReplacementPolicy2(inNodeId, dstNode.getNetId(), w, dstNode.getNetId())
                                                            ) {
                                                            
                                                            removeFromNode_iv = inNodeId; removeToNode_iv= dstNode.getNetId(); putSwitch_iv = swtOff1;
                                                            putSwitch_vi = (swtOff1 % 2 == 0) ? swtOff1+1 : swtOff1-1;
                                                            found_iv = true; removedLinkNode2 = inNodeId;
                                                        }
                                                        
                                                        switchOffset = heuristic_links_get(w,outNodeId);
                                                        if (avPorts == AvailablePorts.OUTPUT && (cls_iv != cls_ui  || swtOff1!=putSwitch_iu) && 
                                                            switchOffset != null && (Integer)switchOffset == swtOff1  &&
                                                            this.areAvailableNodes1(this.getInfraNode(w),this.getInfraNode(outNodeId)) &&
                                                            applyCacheReplacementPolicy2(w, outNodeId, w, dstNode.getNetId())) {
                                                        
                                                            removeFromNode_iv = w; removeToNode_iv = outNodeId; putSwitch_iv = swtOff1;
                                                            putSwitch_vi = (swtOff1 % 2 == 0) ? swtOff1+1 : swtOff1-1;
                                                            found_iv = true; removedLinkNode2 = outNodeId;
                                                        }
                                                    }
                                                }
                                                
                                                if(this.cache_replacement_policy_min_value + this.cache_replacement_policy_min_value2 < global_link_replacement_score &&
                                                		found_ui && found_iv) {
                                                	global_link_replacement_score = this.cache_replacement_policy_min_value + this.cache_replacement_policy_min_value2;
                                                    final_ui_available = ui_available; final_iv_available = iv_available;
                                                    final_middleNode = middleNode; final_cls_ui = cls_ui; final_cls_iv = cls_iv; 
                                                    final_removedLinkNode1 = removedLinkNode1; final_removedLinkNode2 = removedLinkNode2;
                                                    final_removeFromNode_ui = removeFromNode_ui; final_removeToNode_ui = removeToNode_ui;
                                                    final_putSwitch_ui = putSwitch_ui; final_putSwitch_iu = putSwitch_iu;
                                                    final_removeFromNode_iv = removeFromNode_iv; final_removeToNode_iv = removeToNode_iv;
                                                    final_putSwitch_iv = putSwitch_iv; final_putSwitch_vi = putSwitch_vi;
                                                    found = true;
                                                }                                                 
	                                                                              
                                            }
                                            //}
                                                
                                        }
                                    }
                                       
                                    if(found && this.areAvailableNodes1(node,this.getInfraNode(final_middleNode),this.getInfraNode(final_removedLinkNode1),this.getInfraNode(final_removedLinkNode2),dstNode)) {
                                        //System.out.println("7 LinkReplacement2Hop");
                                        if(!final_ui_available) {
                                            //System.out.println("removing "+removeFromNode_ui+" "+removeToNode_ui);
                                            processRemovalHeuristicLink(final_removeFromNode_ui,final_removeToNode_ui);
                                            processRemovalHeuristicLink(final_removeToNode_ui,final_removeFromNode_ui);
                                            this.logRemoveHeuristicLink(1);
                                            //this.logDecrementActivePorts(this.clusters.get(final_cls_ui).get(final_putSwitch_ui).getIndex());
                                            //this.logDecrementActivePorts(this.clusters.get(final_cls_ui).get(final_putSwitch_iu).getIndex());
                                        }
                                        
                                        if(!final_iv_available) {
                                            //System.out.println(" removing "+removeFromNode_iv+" "+removeToNode_iv);
                                            processRemovalHeuristicLink(final_removeFromNode_iv,final_removeToNode_iv);
                                            processRemovalHeuristicLink(final_removeToNode_iv,final_removeFromNode_iv);
                                            this.logRemoveHeuristicLink(1);
                                            //this.logDecrementActivePorts(this.clusters.get(final_cls_iv).get(final_putSwitch_vi).getIndex());
                                            //this.logDecrementActivePorts(this.clusters.get(final_cls_iv).get(final_putSwitch_iv).getIndex());
                                        }                                    
                                        //System.out.println("adding "+putSwitch_ui+" "+node.getNetId()+" "+this.getInfraNode(middleNode).getNetId());
                                        //System.out.println("adding "+putSwitch_iv+" "+this.getInfraNode(middleNode).getNetId()+" "+dstNode.getNetId());
                                        //clsId = this.getClusterId(node,this.getInfraNode(middleNode));
                                        processAdditionHeuristicLink(node.getNetId(),this.getInfraNode(final_middleNode).getNetId(),final_putSwitch_ui);
                                        //swt = clusters.get(final_cls_ui).get(final_putSwitch_ui);    
                                        //swt.addLink(node.getNetId(),this.getInfraNode(final_middleNode).getNetId());
                                        //this.logIncrementActivePorts(this.clusters.get(final_cls_ui).get(final_putSwitch_ui).getIndex());                    
                                        //this.logIncrementAlterations(putSwitch_ui, node);
                                        processAdditionHeuristicLink(this.getInfraNode(final_middleNode).getNetId(),node.getNetId(),final_putSwitch_iu);
                                        //swt = clusters.get(final_cls_ui).get(final_putSwitch_iu);    
                                        //swt.addLink(this.getInfraNode(final_middleNode).getNetId(),node.getNetId());
                                        //this.logIncrementActivePorts(this.clusters.get(final_cls_ui).get(final_putSwitch_iu).getIndex());                    
                                        //this.logIncrementAlterations(putSwitch_iu, this.getInfraNode(middleNode));
                                        
                                        //clsId = this.getClusterId(dstNode,this.getInfraNode(middleNode));
                                        processAdditionHeuristicLink(this.getInfraNode(final_middleNode).getNetId(),dstNode.getNetId(),final_putSwitch_iv);
                                        //swt = clusters.get(final_cls_iv).get(final_putSwitch_iv);    
                                        //swt.addLink(this.getInfraNode(final_middleNode).getNetId(),dstNode.getNetId());
                                        //this.logIncrementActivePorts(this.clusters.get(final_cls_iv).get(final_putSwitch_iv).getIndex());                    
                                        //this.logIncrementAlterations(putSwitch_iv, this.getInfraNode(middleNode));
                                        processAdditionHeuristicLink(dstNode.getNetId(),this.getInfraNode(final_middleNode).getNetId(),final_putSwitch_vi);
                                        //swt = clusters.get(final_cls_iv).get(final_putSwitch_vi);    
                                        //swt.addLink(dstNode.getNetId(),this.getInfraNode(final_middleNode).getNetId());
                                        //this.logIncrementActivePorts(this.clusters.get(final_cls_iv).get(final_putSwitch_vi).getIndex());                    
                                        //this.logIncrementAlterations(putSwitch_vi, dstNode);
                                        
                                        this.logHeuristicLinks(2);
                                        this.areAvailableNodes(node,this.getInfraNode(final_middleNode),this.getInfraNode(final_removedLinkNode1),this.getInfraNode(final_removedLinkNode2),dstNode);
                                    }  else {         							
	    		                	
		    		                	//se nao for possivel, continua com rotacoes de arvore
		    		                	//System.out.println("rotation");
		    		                	this.logHeuristicLinksRefused(1);
		    		                	//se uma das portas estiver ocupada nos 2 casos, verifica a estrutura da arvore, 
		    		                	//escolhe a rotacao e adiciona à fila de "arestas pra adicionar"
		    		                	Rotation op = this.getRotationToPerform(node, dstNode);
	
					                	switch (op) {
						                case NULL:
						                    this.allowRouting(node, dstNode, 1);
						                    break;
						
						                case SEMI_ZIGZIGLEFT_BOTTOMUP:
						                case SEMI_ZIGZIGRIGHT_BOTTOMUP:
						                    if (this.semiZigZigBottomUp(node)) {
						                        System.out.println("semiZigZigBottomUp");
						                        this.logIncrementActiveRequests();
						
						                        InfraNode rfrshNode = this.getInfraNode(nodeId);
						                        InfraNode nxtNode = rfrshNode.getRoutingNode(dstNode);
						
						                        this.configureRoutingMessage(rfrshNode, nxtNode, new RoutingInfoMessage(1));
						
						                    } else {
						                        this.allowRouting(node, dstNode, 2);
						
						                    }
						                    break;
						
						                case SEMI_ZIGZAGLEFT_BOTTOMUP:
						                case SEMI_ZIGZAGRIGHT_BOTTOMUP:
						                    if (this.zigZagBottomUp(node)) {
						                        System.out.println("zigZagBottomUp");
						                        this.logIncrementActiveRequests();
						
						                    } else {
						                        this.allowRouting(node, dstNode, 2);
						
						                    }
						                    break;
						
						                case SEMI_ZIGZIGLEFT_TOPDOWN:
						                    if (this.semiZigZigLeftTopDown(node)) {
						                        System.out.println("semiZigZigLeftTopDown");
						                        this.logIncrementActiveRequests();
						
						                        InfraNode rfrshNode = this.getInfraNode(nodeId);
						                        InfraNode nxtNode = rfrshNode.getRoutingNode(dstNode);
						
						                        this.configureRoutingMessage(rfrshNode, nxtNode, new RoutingInfoMessage(2));
						
						                    } else {
						                        this.allowRouting(node, dstNode, 2);
						
						                    }
						                    break;
						
						                case SEMI_ZIGZAGLEFT_TOPDOWN:
						                    if (this.zigZagLeftTopDown(node)) {
						                        System.out.println("semiZigZagLeftTopDown");
						                        this.logIncrementActiveRequests();
						
						                        InfraNode rfrshNode = this.getInfraNode(nodeId);
						                        InfraNode nxtNode = rfrshNode.getRoutingNode(dstNode);
						
						                        if (nxtNode == rfrshNode.getParent()) {
						                            this.configureRoutingMessage(
						                                rfrshNode, nxtNode, new RoutingInfoMessage(3)
						                            );
						
						                        } else {
						                            this.configureRoutingMessage(
						                                rfrshNode, nxtNode, new RoutingInfoMessage(1)
						                            );
						
						                        }
						
						                    } else {
						                        this.allowRouting(node, dstNode, 2);
						
						                    }
						                    break;
						
						                case SEMI_ZIGZIGRIGHT_TOPDOWN:
						                    if (this.semiZigZigRightTopDown(node)) {
						                        System.out.println("semiZigZigRightTopDown");
						                        this.logIncrementActiveRequests();
						
						                        InfraNode rfrshNode = this.getInfraNode(nodeId);
						                        InfraNode nxtNode = rfrshNode.getRoutingNode(dstNode);
						
						                        this.configureRoutingMessage(rfrshNode, nxtNode, new RoutingInfoMessage(2));
						
						                    } else {
						                        this.allowRouting(node, dstNode, 2);
						
						                    }
						                    break;
						
						                case SEMI_ZIGZAGRIGHT_TOPDOWN:
						                    if (this.zigZagRightTopDown(node)) {
						                        System.out.println("semiZigZagRightTopDown");
						                        this.logIncrementActiveRequests();
						
						                        InfraNode rfrshNode = this.getInfraNode(nodeId);
						                        InfraNode nxtNode = rfrshNode.getRoutingNode(dstNode);
						
						                        if (nxtNode == rfrshNode.getParent()) {
						                            this.configureRoutingMessage(
						                                rfrshNode, nxtNode, new RoutingInfoMessage(3)
						                            );
						
						                        } else {
						                            this.configureRoutingMessage(
						                                rfrshNode, nxtNode, new RoutingInfoMessage(1)
						                            );
						
						                        }
						
						                    } else {
						                        this.allowRouting(node, dstNode, 2);
						
						                    }
						                    break;
						
						                default:
						                    break;
					                	}
				                	}
	    		                }
	                		}
	                	}
                	}
                }
            }

            this.areAvailableNodes(node);
        }
    }
    
    public boolean applyCacheReplacementPolicy(int removeFromNodeId, int removeToNodeId, int putFromNodeId, int putToNodeId) {
        if(        this.cache_replacement_policy == "LFU" &&
                freqHeuristicLinks[removeFromNodeId][removeToNodeId] <= freqHeuristicLinks[putFromNodeId][putToNodeId] &&
                freqHeuristicLinks[removeFromNodeId][removeToNodeId] < this.cache_replacement_policy_min_value) {
                this.cache_replacement_policy_min_value = freqHeuristicLinks[removeFromNodeId][removeToNodeId];
                return true;                
        }
        
        if(        this.cache_replacement_policy == "LRU" &&                
                lastRoundUsedHeuristicLinks[removeFromNodeId][removeToNodeId] <= lastRoundUsedHeuristicLinks[putFromNodeId][putToNodeId] &&
                lastRoundUsedHeuristicLinks[removeFromNodeId][removeToNodeId] < this.cache_replacement_policy_min_value) {
                this.cache_replacement_policy_min_value = lastRoundUsedHeuristicLinks[removeFromNodeId][removeToNodeId];
                //System.out.println("LRU ["+removeFromNodeId+"]["+removeToNodeId+"] "+lastRoundUsedHeuristicLinks[removeFromNodeId][removeToNodeId] + " "+this.cache_replacement_policy_min_value); 
                return true;                
        }
        
        return false;
        
    }
    
    public boolean applyCacheReplacementPolicy2(int removeFromNodeId, int removeToNodeId, int putFromNodeId, int putToNodeId) {
        if(        this.cache_replacement_policy == "LFU" &&
                freqHeuristicLinks[removeFromNodeId][removeToNodeId] <= freqHeuristicLinks[putFromNodeId][putToNodeId] &&
                freqHeuristicLinks[removeFromNodeId][removeToNodeId] < this.cache_replacement_policy_min_value2) {
                this.cache_replacement_policy_min_value2 = freqHeuristicLinks[removeFromNodeId][removeToNodeId];
                return true;                
        }
        
        if(        this.cache_replacement_policy == "LRU" &&                
                lastRoundUsedHeuristicLinks[removeFromNodeId][removeToNodeId] <= lastRoundUsedHeuristicLinks[putFromNodeId][putToNodeId] &&
                lastRoundUsedHeuristicLinks[removeFromNodeId][removeToNodeId] < this.cache_replacement_policy_min_value2) {
                this.cache_replacement_policy_min_value2 = lastRoundUsedHeuristicLinks[removeFromNodeId][removeToNodeId];
                //System.out.println("LRU ["+removeFromNodeId+"]["+removeToNodeId+"] "+lastRoundUsedHeuristicLinks[removeFromNodeId][removeToNodeId] + " "+this.cache_replacement_policy_min_value); 
                return true;                
        }
        
        return false;
        
    }
    
    protected boolean areAvailableNodes1 (InfraNode... nodes) {
        for (InfraNode infNode: nodes) {
            if (infNode.getId() != -1 && this.usedNodes.get(infNode.getId())) {
                //System.out.println("used "+infNode.getNetId());
            	return false;

            }
        }

        return true;
    }
    
    
    public Object heuristic_links_get(int firstKey, int secondKey) {
    	Map<Integer, Integer> innerMap = heuristic_links.get(firstKey);
    	return (innerMap != null) ? innerMap.get(secondKey) : null;
    }
    
    public boolean allowRoutingHeuristicLink(InfraNode node, InfraNode dstNode, NetworkSwitch swt, int routingTimes) {
    	RoutingInfoMessage routMsg = new RoutingInfoMessage(routingTimes);
    	routMsg.setHeuristicLink(true);
    	routMsg.setSwt(swt); 
    	ArrayList<InfraNode> routNodes = new ArrayList<>();
        InfraNode currNode = node;

        
        routNodes.add(currNode);
        InfraNode nxtNode = dstNode;
        if (nxtNode.getId() == -1 || nxtNode.getId() == currNode.getId()) {
            

        } else {
            routNodes.add(nxtNode);
            currNode = nxtNode;
        }

        if (this.areAvailableNodes(routNodes.toArray(new InfraNode[0]))) {
        	int clsId = this.getClusterId(node, dstNode);
        	this.freqSwitchActive[clsId][swt.getOffset()]++;
        	
            this.logIncrementActiveRequests();
            this.configureRoutingMessage(node, dstNode, routMsg);
            //System.out.println("allowRoutingHeuristicLink "+node.getNetId()+" "+dstNode.getNetId());
    		
            return true;
        }

        return false;
    	
    
    }

    /**
     * Creates a RoutingInfoMessage and send it to the NetworkNode equivalent to node
     * if the nodes in the path are available
     * @param node          node with the message
     * @param dstNode       message destination node
     * @param routingTimes  number of times the message should be routed before next step
     * @return              true if message is allowed to rout and false if it isn't
     */
    protected boolean allowRouting (InfraNode node, InfraNode dstNode, int routingTimes) {
        return this.allowRouting(node, dstNode, new RoutingInfoMessage(routingTimes));
    }

    /**
     * This method checks if the nodes in the path of length routMsg.getRoutingTimes of the
     * RoutingInfoMessage, are available, if they are, send it to the equivalent NetworkNode and
     * return true, if they are not return false
     *
     * @param node          node with the message
     * @param dstNode       message destination node
     * @param routMsg       the RoutingInfoMessage
     * @return              true if message is allowed to rout and false if it isn't
     */
    private boolean allowRouting (InfraNode node, InfraNode dstNode, RoutingInfoMessage routMsg) {
        ArrayList<InfraNode> routNodes = new ArrayList<>();
        InfraNode currNode = node;

        routNodes.add(currNode);
        for (int i = 1; i <= routMsg.getRoutingTimes(); i++) {
            InfraNode nxtNode = currNode.getRoutingNode(dstNode);
            if (nxtNode.getId() == -1 || nxtNode.getId() == currNode.getId()) {
                break;

            }

            routNodes.add(nxtNode);
            currNode = nxtNode;
        }

        if (this.areAvailableNodes(routNodes.toArray(new InfraNode[0]))) {
        	int clsId = this.getClusterId(node, node.getRoutingNode(dstNode));
        	boolean downward =  node.getId() > node.getRoutingNode(dstNode).getId();
			boolean left = (downward ?
				node.getId() > node.getRoutingNode(dstNode).getId() :
					node.getRoutingNode(dstNode).getId() > node.getId()
            );
			int swtOffset = (left ? 0 : 2) + (downward ? 0 : 1);
			this.freqSwitchActive[clsId][swtOffset]++;
        	
            this.logIncrementActiveRequests();
            this.configureRoutingMessage(node, node.getRoutingNode(dstNode), routMsg);

            //System.out.println("allowRouting "+node.getNetId()+" "+node.getRoutingNode(dstNode).getNetId());
            return true;
        }

        return false;
    }

        /**
     * Getter for the rotation a node should perfomed to rout a message to the destination node.
     * if the message is at one hop away to it's destination or to the LCA between the src node
     * and the dst node the message is simply routed one time. Else, it returns the appropriated
     * rotation based on the direction the message needs to be routed and the network topology
     * surrounding the involved nodes.
     * @param x         InfraNode with the message
     * @param dstNode   destination InfraNode
     * @return          the decided rotation
     */
    protected Rotation getRotationToPerform (InfraNode x, InfraNode dstNode) {
        Direction direction = x.getRoutingDirection(dstNode);

        if (direction == Direction.PARENTROUT) {
            return Rotation.NULL;

        } else if (direction == Direction.LEFTROUT) {
            return Rotation.NULL;

        } else if (direction == Direction.RIGHTROUT) {
            return Rotation.NULL;

        } else if (
            direction == Direction.PARENT &&
            !(this.isValidNode(x.getParent()) && this.isValidNode(x.getParent().getParent()))
        ) {
            return Rotation.NULL;

        }

        /*bottom-up - BEGIN*/
        if (direction == Direction.PARENT) {
            InfraNode y = x.getParent();
            InfraNode z = y.getParent();
            if (
                this.isValidNode(y.getLeftChild()) && x == y.getLeftChild() &&
                this.isValidNode(z.getLeftChild()) && y == z.getLeftChild()
            ) {
                return Rotation.SEMI_ZIGZIGLEFT_BOTTOMUP;

            } else if (
                this.isValidNode(y.getRightChild()) && x == y.getRightChild() &&
                this.isValidNode(z.getRightChild()) && y == z.getRightChild()
            ) {
                return Rotation.SEMI_ZIGZIGRIGHT_BOTTOMUP;

            } else if (
                this.isValidNode(y.getRightChild()) && x == y.getRightChild() &&
                this.isValidNode(z.getLeftChild()) && y == z.getLeftChild()
            ) {
                return Rotation.SEMI_ZIGZAGLEFT_BOTTOMUP;

            } else if (
                this.isValidNode(y.getLeftChild()) && x == y.getLeftChild() &&
                this.isValidNode(z.getRightChild()) && y == z.getRightChild()
            ) {
                return Rotation.SEMI_ZIGZAGRIGHT_BOTTOMUP;

            } else {
                Tools.fatalError("Network topology for BottomUp not expected");

            }

        /* Top-Down - LEFT - BEGIN */
        } else if (direction == Direction.LEFT) {
            InfraNode y = x.getRoutingNode(dstNode);
            InfraNode z = y.getRoutingNode(dstNode);

            if (x.getLeftChild() == y && y.getLeftChild() == z) {
                return Rotation.SEMI_ZIGZIGLEFT_TOPDOWN;

            } else if (x.getLeftChild() == y && y.getRightChild() == z) {
                return Rotation.SEMI_ZIGZAGLEFT_TOPDOWN;

            } else {
                Tools.fatalError("Network topology for Left TopDown not expected");

            }

        /* Top-Down - RIGHT - BEGIN */
        } else if (direction == Direction.RIGHT) {
            InfraNode y = x.getRoutingNode(dstNode);
            InfraNode z = y.getRoutingNode(dstNode);

            if (x.getRightChild() == y && y.getRightChild() == z) {
                return Rotation.SEMI_ZIGZIGRIGHT_TOPDOWN;

            } else if (x.getRightChild() == y && y.getLeftChild() == z) {
                return Rotation.SEMI_ZIGZAGRIGHT_TOPDOWN;

            } else {
                Tools.fatalError("Network topology for Right TopDown not expected");

            }
        }

        Tools.fatalError("Unexpected rotation");

        return null;
    }

    /**
     * Retrieve the equivalent NetworkNode, inform the next node in the path of the message
     * to the routMsg and send the RoutingInfoMessage to it.
     * @param node      InfraNode hodler of the message
     * @param nxtNode   next node in the message path
     * @param routMsg   the RoutingInfoMessage
     */
    protected void configureRoutingMessage (
        InfraNode node, InfraNode nxtNode, RoutingInfoMessage routMsg
    ) {
        NetworkNode netNode = this.getNetNode(node);
        routMsg.setRoutNodeId(nxtNode.getNetId());

        this.sendDirect(routMsg, netNode);
    }

    /**
     * This method handles the message a NetworkController receives. If it is a OpticalNetMessage,
     * it means that this message has reached it's destination, so the number of completed
     * messages is incremented, the LoggerLayer reports this message information and the weigth
     * in the path between the src and destination node is updated. If it is a NewMessage the
     * number of received messages is incremented. If it is a HasMessage, the sender node is
     * marked as a nodeWithMessage for the controllerStep. If it is a RoutingInfoMessage, the
     * sender node is marked as a routerNode.
     */
    @Override
    public void handleMessages (Inbox inbox) {
        while (inbox.hasNext()) {
            Message msg = inbox.next();

            if (msg instanceof NewMessage) {
                this.rcvMsgs++;

            } else if (msg instanceof HasMessage) {
                HasMessage hasmsg = (HasMessage) msg;
                this.nodesWithMsg.add(hasmsg);

            } else if (msg instanceof RoutingInfoMessage) {
                RoutingInfoMessage routmsg = (RoutingInfoMessage) msg;
                this.routingNodes.add(routmsg);

            } else if (msg instanceof OpticalNetMessage) {
                OpticalNetMessage optmsg = (OpticalNetMessage) msg;
                this.logIncrementCompletedRequests();
                this.logMessageRouting(optmsg.getRouting());

                this.cmpMsgs++;
                this.seq = true;
            }

        }
    }

    /**
     * Debug method used to print the network topology
     */
    public void debugInfraTree () {
        this.debugInfraTree(this.tree.get(this.numNodes));
    }

    /**
     * Recursive debug method to print the network tree in pre-order traversal
     * @param node  current InfraNode
     */
    public void debugInfraTree (InfraNode node) {
        if (node.getId() == -1)
            return;

        node.debugNode();

        this.debugInfraTree(node.getLeftChild());
        this.debugInfraTree(node.getRightChild());
    }

    /* End of Auxiliary Functions */

    /**
     * Control function that ensures the Infrasctructure stored in the NetworkController
     * matches the one represented by the NetworkNode connections
     */
    private void checkRoundConfiguration () {
        if (!this.validTree()) {
            Tools.fatalError("Invalid infra tree");
        }

        for (int i = 0; i < this.assertAlterations.size(); i++) {
            Edge edge = assertAlterations.get(i);
            InfraNode fromNode = edge.getFromNode();
            InfraNode toNode = edge.getToNode();

            if (toNode.getId() == -1 || fromNode.getId() == this.numNodes)
                continue;

            boolean flag = toNode.getParentId() == fromNode.getId();

            int clsId = this.getClusterId(toNode, fromNode);
            int swtOffset = toNode.getParentSwitchOffset();

            if (clsId == -1 || swtOffset == -1) {
                fromNode.debugNode();
                toNode.debugNode();

                Tools.fatalError("cluster or swt offset -1");
            }

            NetworkSwitch swt = this.clusters.get(clsId).get(swtOffset);

            flag &= swt.hasLink(toNode.getNetId(), fromNode.getNetId());

            if (fromNode.getLeftChildId() == toNode.getId()) {
                clsId = this.getClusterId(fromNode, toNode);
                swtOffset = fromNode.getLeftChildSwitchOffset();
                swt = this.clusters.get(clsId).get(swtOffset);
                if (clsId == -1 || swtOffset == -1) {
                    fromNode.debugNode();
                    toNode.debugNode();

                    Tools.fatalError("cluster or swt offset -1");
                }

                flag &= swt.hasLink(fromNode.getNetId(), toNode.getNetId());

            } else if (fromNode.getRightChildId() == toNode.getId()) {
                clsId = this.getClusterId(fromNode, toNode);
                swtOffset = fromNode.getRightChildSwitchOffset();
                if (clsId == -1 || swtOffset == -1) {
                    fromNode.debugNode();
                    toNode.debugNode();

                    Tools.fatalError("cluster or swt offset -1");
                }

                swt = this.clusters.get(clsId).get(swtOffset);

                flag &= swt.hasLink(fromNode.getNetId(), toNode.getNetId());

            } else {
                flag = false;

            }

            if (!flag) {
                fromNode.debugNode();
                toNode.debugNode();

                Tools.fatalError(
                    "" + edge.getFromNodeId() + " not setted as parent of " + edge.getToNodeId()
                );
            }

        }

        for (int i = 0; i < this.numNodes; i++)  {
            if (!this.equivalentNodes(i)) {
                Tools.fatalError(
                    "InfraNode: " + i + " not equivalent to its network correspondent"
                );

            }
        }

        this.assertAlterations = new ArrayList<Edge>();
    }

    /**
     * Method with the controller timeslot operations. Checks the network topology
     * and then informs the nodes allowed to perform rotations or routings this round.
     */
    @Override
    public void controllerStep () {
        this.checkRoundConfiguration();

        for (int i = 0; i <= this.numNodes; i++)
            this.usedNodes.set(i, false);

        this.updateConn();
        this.updateLinks();

        int missingMessages = this.rcvMsgs - this.cmpMsgs;
        System.out.println(
            "Round " + this.getCurrentRound() +
            " Messages: " + this.rcvMsgs +
            " Missing Messages: " + missingMessages
        );
    }

    /**
     * This method confirms that the child and parent nodes of a given InfraNode are the
     * equivalent same to the child and parent nodes of it's respective NetworkNode
     * @param nodeId    the id of the nodes in the controller array
     * @return          true if they are equivalent, false if they are not
     */
    private boolean equivalentNodes (int nodeId) {
        InfraNode infraNode = this.tree.get(nodeId);
        NetworkNode netNode = this.netNodes.get(nodeId);

        boolean flag = infraNode.getId() == netNode.getId() - 1;

        if (infraNode.getLeftChildId() != -1) {
            flag &= infraNode.getLeftChildId() == netNode.getLeftChildId() - 1;

            int clsId = this.getClusterId(infraNode, infraNode.getLeftChild());
            int swtOffset = infraNode.getLeftChildSwitchOffset();

            if (swtOffset == -1) {
                infraNode.debugNode();
                netNode.debugNode();
                return false;

            }

            NetworkSwitch swt = this.clusters.get(clsId).get(swtOffset);

            flag &= swt.hasLink(infraNode.getNetId(), infraNode.getLeftChild().getNetId());

        } else {
            flag &= netNode.getLeftChildId() == -1;
            flag &= infraNode.getLeftChildSwitchOffset() == -1;

        }

        if (infraNode.getRightChildId() != -1) {
            flag &= infraNode.getRightChildId() == netNode.getRightChildId() - 1;

            int clsId = this.getClusterId(infraNode, infraNode.getRightChild());
            int swtOffset = infraNode.getRightChildSwitchOffset();

            if (swtOffset == -1) {
                infraNode.debugNode();
                netNode.debugNode();
                return false;

            }

            NetworkSwitch swt = this.clusters.get(clsId).get(swtOffset);

            flag &= swt.hasLink(infraNode.getNetId(), infraNode.getRightChild().getNetId());

        } else {
            flag &= netNode.getRightChildId() == -1;
            flag &= infraNode.getRightChildSwitchOffset() == -1;

        }

        if (infraNode.getParentId() != -1 && infraNode.getParentId() != this.numNodes) {
            flag &= infraNode.getParentId() == netNode.getParentId() - 1;

            int clsId = this.getClusterId(infraNode, infraNode.getParent());
            int swtOffset = infraNode.getParentSwitchOffset();

            if (swtOffset == -1) {
                infraNode.debugNode();
                netNode.debugNode();
                return false;

            }

            NetworkSwitch swt = this.clusters.get(clsId).get(swtOffset);

            flag &= swt.hasLink(infraNode.getNetId(), infraNode.getParent().getNetId());

        } else {
            flag &= netNode.getParentId() == -1;
            flag &= infraNode.getParentSwitchOffset() == -1;

        }

        if (!flag) {
            infraNode.debugNode();
            netNode.debugNode();
        }

        return flag;
    }

    /**
     * This function ensures that the represented tree topology is of a Binary Search Tree
     */
    private boolean validTree () {
        InfraNode rootNode = this.getInfraNode(this.numNodes + 1);
        return this.validSubtree(rootNode.getLeftChild(), 0, this.numNodes - 1);
    }

    /**
     * Returns true if all the nodes inside a ancestor node subtree are inside the range
     * minId and maxId of the node. Should be re-formulated to reduce number of redundant calls.
     * @param x     InfraNode currentNode
     * @param min   Minimum id of the current ancestor
     * @param max   Maximum id of the current ancestor
     * @return      true if all the nodes inside a ancestor node subtree are inside the range
     */
    private boolean validSubtree (InfraNode x, int min, int max) {
        if (x.getId() == -1) {
            return true;

        }

        if (x.getId() < min || x.getId() > max) {
            x.debugNode();
            return false;

        }

        return (
            this.validSubtree(x.getLeftChild(), min, x.getId() - 1) &&
            this.validSubtree(x.getRightChild(), x.getId() + 1, max)
        );
    }

    @Override
    public void draw (Graphics g, PositionTransformation pt, boolean highlight) { }

}
