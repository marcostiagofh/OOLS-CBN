package projects.bstOpticalNet.nodes.nodeImplementations;

import java.util.List;
import java.util.AbstractMap;
import java.util.Map;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;

public class LinksBetweenClusters {
    private int[][] linkMatrix; // Matriz c por c para os links entre clusters
    private List<List<Map.Entry<Integer, Integer>>> priorityQueues; // Lista de listas de pares (cluster, links)

    public LinksBetweenClusters(int c) {
        linkMatrix = new int[c][c]; // Inicializa a matriz
        priorityQueues = new ArrayList<>(c);

        // Inicializa as listas de prioridades para cada cluster
        for (int i = 0; i < c; i++) {
            List<Map.Entry<Integer, Integer>> priorityList = new ArrayList<>();
            for (int j = 0; j < c; j++) {                
            	priorityList.add(new AbstractMap.SimpleEntry<>(j, 0)); // Adiciona o par (cluster, links)                
            }
            priorityQueues.add(priorityList);
        }
    }

    // Função para adicionar um link entre dois clusters (incrementa linkMatrix e atualiza priorityQueue)
    public void addLink(int i, int j) {
        // Incrementa a célula da matriz
        int valor = linkMatrix[i][j];
        linkMatrix[i][j]++;
        // Atualiza a lista de prioridades
        updatePriorityQueue(i, j, valor, valor + 1);
    }

    // Função para remover um link entre dois clusters (decrementa linkMatrix e atualiza priorityQueue)
    public void removeLink(int i, int j) {
        // Decrementa a célula da matriz
    	int valor = linkMatrix[i][j];
        linkMatrix[i][j]--;

        // Atualiza a lista de prioridades
        updatePriorityQueue(i, j, valor, valor - 1);
    }

    // Função auxiliar para atualizar a lista de prioridades de um cluster de maneira eficiente
    private void updatePriorityQueue(int i, int j, int oldLinks, int newLinks) {
        List<Map.Entry<Integer, Integer>> priorityList = priorityQueues.get(i);

        // Criar o par (j, oldLinks) para a busca binária
        Map.Entry<Integer, Integer> oldEntry = new AbstractMap.SimpleEntry<>(j, oldLinks);

        // Busca binária para encontrar a posição com base no valor de oldLinks
        int index = Collections.binarySearch(priorityList, oldEntry, Comparator.comparingInt(Map.Entry::getValue));

        // Se a posição é encontrada (index >= 0), realizamos a busca linear pela chave j na faixa de valores com oldLinks
        if (index >= 0) {
            // Percorrer para trás até encontrar o início da faixa com oldLinks
            int startIndex = index;
            while (startIndex > 0 && priorityList.get(startIndex - 1).getValue() == oldLinks) {
                startIndex--;
            }

            // Percorrer para frente até encontrar o par com a chave j
            for (int pos = startIndex; pos < priorityList.size() && priorityList.get(pos).getValue() == oldLinks; pos++) {
                if (priorityList.get(pos).getKey().equals(j)) {
                    // Remover a entrada correspondente à chave j
                    priorityList.remove(pos);
                    break;
                }
            }
        }


        // Criar o novo par (j, newLinks) e inserir na posição correta
        Map.Entry<Integer, Integer> newEntry = new AbstractMap.SimpleEntry<>(j, newLinks);

        // Busca binária para encontrar a posição de inserção baseada no valor de newLinks
        int insertIndex = Collections.binarySearch(priorityList, newEntry, Comparator.comparingInt(Map.Entry::getValue));

        if (insertIndex < 0) {
            // Converter o resultado negativo da busca binária para a posição de inserção
            insertIndex = -(insertIndex + 1);
        }

        // Inserir o novo par na posição correta
        priorityList.add(insertIndex, newEntry);
    }

    // Função auxiliar para encontrar a posição da entrada correta
    private int findEntryByKeyAndValue(List<Map.Entry<Integer, Integer>> priorityList, int index, int key, int value) {
        // Verifica à esquerda da posição encontrada para achar o cluster j
        for (int left = index; left >= 0 && priorityList.get(left).getValue() == value; left--) {
            if (priorityList.get(left).getKey() == key) {
                return left; // Retorna a posição exata da entrada a ser removida
            }
        }

        // Verifica à direita da posição encontrada
        for (int right = index; right < priorityList.size() && priorityList.get(right).getValue() == value; right++) {
            if (priorityList.get(right).getKey() == key) {
                return right; // Retorna a posição exata da entrada a ser removida
            }
        }

        return -1; // Retorna -1 se não encontrar a entrada
    }
	
    public List<Map.Entry<Integer, Integer>> getTopNEntries(int i, int n) {
        List<Map.Entry<Integer, Integer>> priorityList = priorityQueues.get(i);
        List<Map.Entry<Integer, Integer>> topN = new ArrayList<>();
        
        // Limita o número de entradas a retornar ao tamanho máximo da lista ou n, o que for menor
        int limit = Math.min(n, priorityList.size());

        // Adiciona os primeiros 'n' elementos da lista ordenada
        for (int count = 0; count < limit; count++) {
            topN.add(priorityList.get(count));
        }
        
        return topN;
    }
    
	// Função para obter a matriz de links
	public int[][] getLinkMatrix() {
	    return linkMatrix;
	}
	
	// Função para obter a lista de prioridades de um cluster
	public List<Map.Entry<Integer, Integer>> getPriorityQueue(int i) {
	    return priorityQueues.get(i);
	}
	
	// Função para consultar a entrada com menor número de links em lista[i]
	public Map.Entry<Integer, Integer> getMinLinksEntry(int i) {
	    // Retorna o primeiro elemento da lista, que é o com menor número de links
	    return priorityQueues.get(i).isEmpty() ? null : priorityQueues.get(i).get(0);
	}
	
	// Função auxiliar para imprimir o estado atual da matriz e das listas de prioridades
	public void printState() {
	    /*for (int i = 0; i < linkMatrix.length; i++) {
	        for (int j = 0; j < linkMatrix[i].length; j++) {
	            System.out.print(linkMatrix[i][j] + " ");
	        }
	        System.out.println();
	    }
	    System.out.println();
	     */
	    for (int i = 0; i < priorityQueues.size(); i++) {
	        List<Map.Entry<Integer, Integer>> queue = priorityQueues.get(i);
	        System.out.println("Cluster i" + i + ":");
	
	        for (Map.Entry<Integer, Integer> entry : queue) {
	            System.out.println("  Cluster j" + entry.getKey() + " - " + entry.getValue() + " links");
	        }
	    }
	    System.out.println();
	}
}